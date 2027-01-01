package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class SupplierStockRoute extends RouteBuilder {

    @Override
    public void configure() {
        rest("/supplier-stock")
            .get("/{sku}").outType(SupplierStock.class).to("direct:getSupplierStock");

        from("direct:getSupplierStock")
            .routeId("supplier-stock")
            .setBody(simple("<GetStock xmlns=\"http://greenfarm.example/stock\"><sku>${header.sku}</sku></GetStock>"))
            .removeHeaders("*")
            .to("cxf:http://{{supplier.host}}/services/stock?wsdlURL=wsdl/stock.wsdl&dataFormat=PAYLOAD")
            .convertBodyTo(String.class)
            .log("Supplier answered: ${body}")
            .unmarshal().jacksonXml(SupplierStock.class)
            .removeHeaders("*");
    }
}
