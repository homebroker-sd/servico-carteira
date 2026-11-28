package br.ufpb.homebroker.carteira.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "transacoes_processadas")
@Getter
@Setter
@NoArgsConstructor
public class TransacaoProcessada {

    @Id
    private UUID orderId;

    @Column(nullable = false)
    private Long contaId;

    @Column(nullable = false)
    private String tipo; // DEBITO, CREDITO_ATIVO, ESTORNO

    @Column(nullable = false)
    private BigDecimal valor;

    @Column(nullable = false)
    private LocalDateTime dataProcessamento;

    public TransacaoProcessada(UUID orderId, Long contaId, String tipo, BigDecimal valor) {
        this.orderId = orderId;
        this.contaId = contaId;
        this.tipo = tipo;
        this.valor = valor;
        this.dataProcessamento = LocalDateTime.now();
    }
}