package br.ufpb.homebroker.carteira.dto;

import java.time.LocalDateTime;

public record ErroResponse(
        LocalDateTime timestamp,
        String erro,
        String mensagem
) {}