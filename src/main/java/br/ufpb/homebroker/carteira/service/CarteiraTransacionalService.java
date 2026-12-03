package br.ufpb.homebroker.carteira.service;

import br.ufpb.homebroker.carteira.dto.AtivoRequest;
import br.ufpb.homebroker.carteira.dto.DebitoRequest;
import br.ufpb.homebroker.carteira.exception.SaldoInsuficienteException;
import br.ufpb.homebroker.carteira.model.Conta;
import br.ufpb.homebroker.carteira.model.PosicaoAtivo;
import br.ufpb.homebroker.carteira.model.TransacaoProcessada;
import br.ufpb.homebroker.carteira.repository.ContaRepository;
import br.ufpb.homebroker.carteira.repository.PosicaoAtivoRepository;
import br.ufpb.homebroker.carteira.repository.TransacaoProcessadaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
public class CarteiraTransacionalService {

    private final ContaRepository contaRepository;
    private final PosicaoAtivoRepository posicaoAtivoRepository;
    private final TransacaoProcessadaRepository transacaoRepository;

    @Transactional
    public void executarDebito(Long contaId, DebitoRequest request) {
        if (request.orderId() != null && transacaoRepository.existsById(request.orderId())) {
            return;
        }

        Conta conta = contaRepository.findById(contaId)
                .orElseThrow(() -> new IllegalArgumentException("Conta nao encontrada: " + contaId));

        if (conta.getSaldo().compareTo(request.valor()) < 0) {
            throw new SaldoInsuficienteException(
                    "Saldo atual (R$ " + conta.getSaldo() + ") insuficiente para debitar R$ " + request.valor()
            );
        }

        conta.setSaldo(conta.getSaldo().subtract(request.valor()));
        contaRepository.save(conta);

        if (request.orderId() != null) {
            transacaoRepository.save(
                    TransacaoProcessada.builder()
                            .orderId(request.orderId())
                            .conta(conta)
                            .tipo("DEBITO")
                            .valor(request.valor())
                            .build()
            );
        }
    }

    @Transactional
    public void executarAdicaoAtivo(Long contaId, AtivoRequest request) {
        Conta conta = contaRepository.findById(contaId)
                .orElseThrow(() -> new IllegalArgumentException("Conta nao encontrada: " + contaId));

        String tickerNormalizado = request.ticker().toUpperCase();

        PosicaoAtivo posicao = posicaoAtivoRepository
                .findByConta_IdAndTicker(contaId, tickerNormalizado)
                .orElseGet(() -> PosicaoAtivo.builder()
                        .conta(conta)
                        .ticker(tickerNormalizado)
                        .quantidade(0)
                        .precoMedio(BigDecimal.ZERO)
                        .build());

        int novaQuantidade = posicao.getQuantidade() + request.quantidade();
        BigDecimal totalAnterior = posicao.getPrecoMedio().multiply(BigDecimal.valueOf(posicao.getQuantidade()));
        BigDecimal totalNovo = request.precoUnitario().multiply(BigDecimal.valueOf(request.quantidade()));
        BigDecimal novoPrecoMedio = totalAnterior.add(totalNovo)
                .divide(BigDecimal.valueOf(novaQuantidade), 2, RoundingMode.HALF_UP);

        posicao.setQuantidade(novaQuantidade);
        posicao.setPrecoMedio(novoPrecoMedio);
        posicaoAtivoRepository.save(posicao);
    }

    @Transactional
    public void executarEstorno(Long contaId, DebitoRequest request) {
        Conta conta = contaRepository.findById(contaId)
                .orElseThrow(() -> new IllegalArgumentException("Conta nao encontrada: " + contaId));

        conta.setSaldo(conta.getSaldo().add(request.valor()));
        contaRepository.save(conta);

        if (request.orderId() != null) {
            transacaoRepository.save(
                    TransacaoProcessada.builder()
                            .orderId(request.orderId())
                            .conta(conta)
                            .tipo("ESTORNO")
                            .valor(request.valor())
                            .build()
            );
        }
    }
}