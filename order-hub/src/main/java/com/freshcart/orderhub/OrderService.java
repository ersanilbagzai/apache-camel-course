package com.freshcart.orderhub;

import org.apache.camel.Header;
import org.springframework.stereotype.Component;

@Component
public class OrderService {

    public String clean(String body) {
        return body.trim().toUpperCase();
    }

    public String tag(String body, String label) {
        return body + " [" + label + "]";
    }

    public void audit(String body, @Header("customer") String customer) {
        System.out.println("AUDIT: " + body + " of " + customer);
    }
}
