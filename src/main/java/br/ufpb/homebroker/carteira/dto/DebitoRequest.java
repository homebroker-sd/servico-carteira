package br.ufpb.homebroker.carteira.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record DebitoRequest(
        UUID orderId,
        BigDecimal valor
) {}