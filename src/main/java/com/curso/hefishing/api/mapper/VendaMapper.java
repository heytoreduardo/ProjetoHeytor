package com.curso.hefishing.api.mapper;

import com.curso.hefishing.api.dto.ItemVendaResponse;
import com.curso.hefishing.api.dto.VendaResponse;
import com.curso.hefishing.api.dto.VendaResumoResponse;
import com.curso.hefishing.domain.ItemVenda;
import com.curso.hefishing.domain.Venda;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class VendaMapper {

    public VendaResponse toResponse(Venda venda) {
        List<ItemVendaResponse> itens = venda.getItens()
                .stream()
                .map(this::toItemResponse)
                .toList();

        return new VendaResponse(
                venda.getId(),
                venda.getCliente().getId(),
                venda.getCliente().getPessoa().getNome(),
                venda.getVendedor().getId(),
                venda.getVendedor().getPessoa().getNome(),
                venda.getDataVenda(),
                venda.getStatus(),
                itens,
                venda.calcularTotal()
        );
    }

    public VendaResumoResponse toResumo(Venda venda) {
        return new VendaResumoResponse(
                venda.getId(),
                venda.getCliente().getId(),
                venda.getCliente().getPessoa().getNome(),
                venda.getVendedor().getId(),
                venda.getVendedor().getPessoa().getNome(),
                venda.getDataVenda(),
                venda.getStatus()
        );
    }

    private ItemVendaResponse toItemResponse(ItemVenda item) {
        return new ItemVendaResponse(
                item.getId(),
                item.getProduto().getId(),
                item.getProduto().getDescricao(),
                item.getQuantidade(),
                item.getValorUnitario(),
                item.calcularSubtotal()
        );
    }
}
