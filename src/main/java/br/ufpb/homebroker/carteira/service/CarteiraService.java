package br.ufpb.homebroker.carteira.service;

import br.ufpb.homebroker.carteira.dto.AtivoRequest;
import br.ufpb.homebroker.carteira.dto.CarteiraResponse;
import br.ufpb.homebroker.carteira.dto.DebitoRequest;
import br.ufpb.homebroker.carteira.dto.MetricasResponse;
import br.ufpb.homebroker.carteira.exception.SaldoInsuficienteException;
import br.ufpb.homebroker.carteira.model.Conta;
import br.ufpb.homebroker.carteira.model.PosicaoAtivo;
import br.ufpb.homebroker.carteira.repository.ContaRepository;
import br.ufpb.homebroker.carteira.repository.PosicaoAtivoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class CarteiraService {

    private static final Logger log = LoggerFactory.getLogger(CarteiraService.class);

    private final CarteiraTransacionalService transacionalService;
    private final ContaRepository contaRepository;
    private final PosicaoAtivoRepository posicaoAtivoRepository;

    // 1. Monitor explícito por conta (Exclusão Mútua com fila justa FIFO)
    private final ConcurrentMap<Long, ReentrantLock> monitoresPorConta = new ConcurrentHashMap<>();

    // 2. Semáforo para controle de admissão (protege o pool do banco contra sobrecarga)
    private final Semaphore semaforoBanco = new Semaphore(10, true);

    // 3. Contadores Atômicos (Lock-Free) para telemetria na apresentação
    private final AtomicInteger totalDebitosAprovados = new AtomicInteger(0);
    private final AtomicInteger totalBloqueiosSaldo = new AtomicInteger(0);

    public CarteiraService(
            CarteiraTransacionalService transacionalService,
            ContaRepository contaRepository,
            PosicaoAtivoRepository posicaoAtivoRepository) {
        this.transacionalService = transacionalService;
        this.contaRepository = contaRepository;
        this.posicaoAtivoRepository = posicaoAtivoRepository;
    }

    private ReentrantLock obterMonitor(Long contaId) {
        return monitoresPorConta.computeIfAbsent(contaId, id -> new ReentrantLock(true));
    }

    public CarteiraResponse consultarCarteira(Long contaId) {
        Conta conta = contaRepository.findById(contaId)
                .orElseThrow(() -> new IllegalArgumentException("Conta nao encontrada: " + contaId));
        List<PosicaoAtivo> ativos = posicaoAtivoRepository.findByContaId(contaId);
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
        monitor.lock();
        try {
            transacionalService.executarAdicaoAtivo(contaId, request);
        } finally {
            monitor.unlock();
        }
    }

    public void estornarSaldo(Long contaId, DebitoRequest request) {
        ReentrantLock monitor = obterMonitor(contaId);
        monitor.lock();
        try {
            transacionalService.executarEstorno(contaId, request);
        } finally {
            monitor.unlock();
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