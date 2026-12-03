package br.ufpb.homebroker.carteira.repository;

import br.ufpb.homebroker.carteira.model.PosicaoAtivo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PosicaoAtivoRepository extends JpaRepository<PosicaoAtivo, Long> {
    List<PosicaoAtivo> findByConta_Id(Long contaId);
    Optional<PosicaoAtivo> findByConta_IdAndTicker(Long contaId, String ticker);
}