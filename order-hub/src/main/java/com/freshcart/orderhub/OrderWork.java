package com.freshcart.orderhub;

import org.springframework.stereotype.Component;

@Component
public class OrderWork {

    public void process(Order order) throws InterruptedException {
        Thread.sleep(10000);
    }
}
