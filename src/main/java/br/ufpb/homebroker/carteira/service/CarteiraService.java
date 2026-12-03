package br.ufpb.homebroker.carteira.service;

import br.ufpb.homebroker.carteira.dto.AtivoRequest;
import br.ufpb.homebroker.carteira.dto.CarteiraResponse;
import br.ufpb.homebroker.carteira.dto.DebitoRequest;
import br.ufpb.homebroker.carteira.dto.MetricasResponse;
import br.ufpb.homebroker.carteira.dto.PosicaoAtivoResponse;
import br.ufpb.homebroker.carteira.exception.SaldoInsuficienteException;
import br.ufpb.homebroker.carteira.model.Conta;
import br.ufpb.homebroker.carteira.repository.ContaRepository;
import br.ufpb.homebroker.carteira.repository.PosicaoAtivoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

@Slf4j
@Service
@RequiredArgsConstructor
public class CarteiraService {

    private final CarteiraTransacionalService transacionalService;
    private final ContaRepository contaRepository;
    private final PosicaoAtivoRepository posicaoAtivoRepository;

    private final ConcurrentMap<Long, ReentrantLock> monitoresPorConta = new ConcurrentHashMap<>();
    private final Semaphore semaforoBanco = new Semaphore(10, true);
    private final AtomicInteger totalDebitosAprovados = new AtomicInteger(0);
    private final AtomicInteger totalBloqueiosSaldo = new AtomicInteger(0);

    private ReentrantLock obterMonitor(Long contaId) {
        return monitoresPorConta.computeIfAbsent(contaId, id -> new ReentrantLock(true));
    }

    @Transactional(readOnly = true)
    public CarteiraResponse consultarCarteira(Long contaId) {
        Conta conta = contaRepository.findById(contaId)
                .orElseThrow(() -> new IllegalArgumentException("Conta nao encontrada: " + contaId));

        List<PosicaoAtivoResponse> ativos = posicaoAtivoRepository.findByConta_Id(contaId)
                .stream()
                .map(PosicaoAtivoResponse::fromEntity)
                .toList();

        return new CarteiraResponse(conta.getId(), conta.getTitular(), conta.getSaldo(), ativos);
    }

    public void debitarSaldo(Long contaId, DebitoRequest request) {
        ReentrantLock monitor = obterMonitor(contaId);
        String threadAtual = Thread.currentThread().getName();

        try {
            semaforoBanco.acquire();
            try {
                if (!monitor.tryLock(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timeout aguardando liberacao da conta " + contaId);
                }
                try {
                    log.info("[{}] Entrou na regiao critica da conta {} (fila aguardando: {})",
                            threadAtual, contaId, monitor.getQueueLength());

                    transacionalService.executarDebito(contaId, request);
                    int aprovados = totalDebitosAprovados.incrementAndGet();

                    log.info("[{}] Debito de R$ {} APROVADO. Total aprovados: {}",
                            threadAtual, request.valor(), aprovados);

                } catch (SaldoInsuficienteException e) {
                    int bloqueados = totalBloqueiosSaldo.incrementAndGet();
                    log.warn("[{}] Debito NEGADO por saldo insuficiente. Total bloqueados: {}",
                            threadAtual, bloqueados);
                    throw e;
                } finally {
                    monitor.unlock();
                }
            } finally {
                semaforoBanco.release();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Thread interrompida durante processamento da carteira", e);
        }
    }

    public void adicionarAtivo(Long contaId, AtivoRequest request) {
        ReentrantLock monitor = obterMonitor(contaId);
        try {
            semaforoBanco.acquire();
            try {
                if (!monitor.tryLock(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timeout aguardando liberacao da conta " + contaId);
                }
                try {
                    transacionalService.executarAdicaoAtivo(contaId, request);
                } finally {
                    monitor.unlock();
                }
            } finally {
                semaforoBanco.release();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Thread interrompida ao adicionar ativo", e);
        }
    }

    public void estornarSaldo(Long contaId, DebitoRequest request) {
        ReentrantLock monitor = obterMonitor(contaId);
        try {
            semaforoBanco.acquire();
            try {
                if (!monitor.tryLock(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timeout aguardando liberacao da conta " + contaId);
                }
                try {
                    transacionalService.executarEstorno(contaId, request);
                } finally {
                    monitor.unlock();
                }
            } finally {
                semaforoBanco.release();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Thread interrompida ao estornar saldo", e);
        }
    }

    public MetricasResponse obterMetricasConcorrencia() {
        return new MetricasResponse(
                totalDebitosAprovados.get(),
                totalBloqueiosSaldo.get(),
                semaforoBanco.availablePermits(),
                monitoresPorConta.size()
        );
    }
}