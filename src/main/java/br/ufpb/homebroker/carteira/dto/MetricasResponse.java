package br.ufpb.homebroker.carteira.dto;

public record MetricasResponse(
        int debitosAprovados,
        int bloqueiosPorSaldoInsuficiente,
        int permissoesSemaforoDisponiveis,
        int contasMonitoradasEmMemoria
) {}