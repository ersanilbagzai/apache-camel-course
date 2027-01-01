package com.greenfarm.stock;

import java.util.Map;

import org.apache.cxf.binding.soap.SoapFault;
import org.springframework.stereotype.Component;

@Component
public class StockList {

    private final Map<String, Integer> onHand = Map.of("APPLE-1KG", 42, "MILK-1L", 7);

    public String find(GetStock question) {
        String sku = question.sku();
        if (sku == null || !onHand.containsKey(sku)) {
            throw new SoapFault("no article " + sku, SoapFault.FAULT_CODE_CLIENT);
        }
        return "<GetStockResponse xmlns=\"http://greenfarm.example/stock\">"
                + "<sku>" + sku + "</sku><onHand>" + onHand.get(sku) + "</onHand>"
                + "</GetStockResponse>";
    }
}
