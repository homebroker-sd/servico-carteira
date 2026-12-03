package br.ufpb.homebroker.carteira.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record AtivoRequest(
        UUID orderId,
        String ticker,
        Integer quantidade,
        BigDecimal precoUnitario
) {}