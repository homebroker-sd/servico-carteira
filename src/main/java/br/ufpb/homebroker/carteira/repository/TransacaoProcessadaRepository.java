package br.ufpb.homebroker.carteira.repository;

import br.ufpb.homebroker.carteira.model.TransacaoProcessada;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface TransacaoProcessadaRepository extends JpaRepository<TransacaoProcessada, UUID> {
}