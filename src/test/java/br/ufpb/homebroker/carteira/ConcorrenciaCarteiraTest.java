package br.ufpb.homebroker.carteira;

import br.ufpb.homebroker.carteira.dto.DebitoRequest;
import br.ufpb.homebroker.carteira.exception.SaldoInsuficienteException;
import br.ufpb.homebroker.carteira.model.Conta;
import br.ufpb.homebroker.carteira.repository.ContaRepository;
import br.ufpb.homebroker.carteira.service.CarteiraService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class ConcorrenciaCarteiraTest {

    @Autowired
    private CarteiraService carteiraService;

    @Autowired
    private ContaRepository contaRepository;

    @Test
    void deveImpedirGastoDuploCom100ThreadsSimultaneas() throws InterruptedException {
        // Garante que a conta 1 começa com exatamente R$ 100.00
        Conta conta = contaRepository.findById(1L).orElseThrow();
        conta.setSaldo(new BigDecimal("100.00"));
        contaRepository.save(conta);

        int totalThreads = 1000;
        BigDecimal valorPorCompra = new BigDecimal("50.00");

        ExecutorService pool = Executors.newFixedThreadPool(totalThreads);
        CountDownLatch largada = new CountDownLatch(1);
        CountDownLatch termino = new CountDownLatch(totalThreads);

        AtomicInteger sucessos = new AtomicInteger(0);
        AtomicInteger falhasSaldo = new AtomicInteger(0);

        for (int i = 0; i < totalThreads; i++) {
            pool.submit(() -> {
                try {
                    // Todas as 100 threads travam aqui para disparar no exato mesmo microssegundo
                    largada.await();
                    carteiraService.debitarSaldo(1L, new DebitoRequest(UUID.randomUUID(), valorPorCompra));
                    sucessos.incrementAndGet();
                } catch (SaldoInsuficienteException e) {
                    falhasSaldo.incrementAndGet();
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    termino.countDown();
                }
            });
        }

        // Dá o tiro de largada para todas as 100 threads ao mesmo tempo
        largada.countDown();
        termino.await();
        pool.shutdown();

        Conta contaFinal = contaRepository.findById(1L).orElseThrow();

        System.out.println("=========================================");
        System.out.println("RESULTADO DO TESTE DE CONCORRENCIA (1000 THREADS)");
        System.out.println("Compras aprovadas: " + sucessos.get());
        System.out.println("Compras bloqueadas: " + falhasSaldo.get());
        System.out.println("Saldo final na conta: R$ " + contaFinal.getSaldo());
        System.out.println("=========================================");

        assertEquals(2, sucessos.get(), "Apenas 2 compras de R$ 50 deveriam ser aprovadas");
        assertEquals(998, falhasSaldo.get(), "98 compras deveriam ser barradas");
        assertEquals(0, new BigDecimal("0.00").compareTo(contaFinal.getSaldo()), "Saldo final deve ser R$ 0.00");
    }
}