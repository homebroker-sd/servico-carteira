package br.ufpb.homebroker.carteira.controller;

import br.ufpb.homebroker.carteira.dto.AtivoRequest;
import br.ufpb.homebroker.carteira.dto.CarteiraResponse;
import br.ufpb.homebroker.carteira.dto.DebitoRequest;
import br.ufpb.homebroker.carteira.service.CarteiraService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/contas")
@RequiredArgsConstructor
public class CarteiraController {

    private final CarteiraService carteiraService;

    @GetMapping("/{id}")
    public ResponseEntity<CarteiraResponse> consultarCarteira(@PathVariable Long id) {
        return ResponseEntity.ok(carteiraService.consultarCarteira(id));
    }

    @PostMapping("/{id}/debitar")
    public ResponseEntity<Void> debitar(@PathVariable Long id, @RequestBody DebitoRequest request) {
        carteiraService.debitarSaldo(id, request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/ativos")
    public ResponseEntity<Void> adicionarAtivo(@PathVariable Long id, @RequestBody AtivoRequest request) {
        carteiraService.adicionarAtivo(id, request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/estornar")
    public ResponseEntity<Void> estornar(@PathVariable Long id, @RequestBody DebitoRequest request) {
        carteiraService.estornarSaldo(id, request);
        return ResponseEntity.ok().build();
    }
}