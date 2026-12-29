#!/bin/sh
# Writes an order file slowly, like a big upload: one line every second.
# Usage: sh samples/slow-import.sh orders/in/orders-slow.csv
{
  echo "orderId,customer,country,amount"
  for i in 1 2 3 4; do
    sleep 1
    echo "330$i,Ravi,IN,${i}00.00"
  done
} > "$1"
