package br.ufpb.homebroker.carteira.repository;

import br.ufpb.homebroker.carteira.model.Conta;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContaRepository extends JpaRepository<Conta, Long> {
}