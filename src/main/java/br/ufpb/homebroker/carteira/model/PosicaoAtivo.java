package br.ufpb.homebroker.carteira.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "posicoes_ativos",
    uniqueConstraints = @UniqueConstraint(columnNames = {"conta_id", "ticker"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PosicaoAtivo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "conta_id", nullable = false)
    private Long contaId;

    @Column(nullable = false)
    private String ticker;

    @Column(nullable = false)
    private Integer quantidade;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal precoMedio;

    public PosicaoAtivo(Long contaId, String ticker, Integer quantidade, BigDecimal precoMedio) {
        this.contaId = contaId;
        this.ticker = ticker;
        this.quantidade = quantidade;
        this.precoMedio = precoMedio;
    }
}