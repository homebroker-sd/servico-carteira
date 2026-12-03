package br.ufpb.homebroker.carteira.config;

import br.ufpb.homebroker.carteira.model.Conta;
import br.ufpb.homebroker.carteira.repository.ContaRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initDatabase(ContaRepository contaRepository) {
        return args -> {
            if (contaRepository.count() == 0) {
                Conta contaTeste = Conta.builder()
                        .titular("Kaio Renato")
                        .saldo(new BigDecimal("100.00"))
                        .build();

                contaRepository.save(contaTeste);
                System.out.println(">>> Conta de teste criada: ID 1 | Saldo: R$ 100.00");
            }
        };
    }
}