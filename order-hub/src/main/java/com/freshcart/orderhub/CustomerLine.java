package com.freshcart.orderhub;

import org.apache.camel.dataformat.bindy.annotation.CsvRecord;
import org.apache.camel.dataformat.bindy.annotation.DataField;

@CsvRecord(separator = ",", skipFirstLine = true)
public class CustomerLine {

    @DataField(pos = 1)
    private String customerId;

    @DataField(pos = 2)
    private String name;

    @DataField(pos = 3)
    private String country;

    public String getCustomerId() {
        return customerId;
    }

    public String getName() {
        return name;
    }

    public String getCountry() {
        return country;
    }
}
