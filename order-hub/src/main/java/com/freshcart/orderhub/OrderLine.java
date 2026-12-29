package com.freshcart.orderhub;

import org.apache.camel.dataformat.bindy.annotation.CsvRecord;
import org.apache.camel.dataformat.bindy.annotation.DataField;

@CsvRecord(separator = ",", skipFirstLine = true)
public class OrderLine {

    @DataField(pos = 1)
    private String orderId;

    @DataField(pos = 2)
    private String customer;

    @DataField(pos = 3, required = true)
    private String country;

    @DataField(pos = 4, required = true)
    private double amount;

    public String getOrderId() {
        return orderId;
    }

    public String getCustomer() {
        return customer;
    }

    public String getCountry() {
        return country;
    }

    public double getAmount() {
        return amount;
    }
}
