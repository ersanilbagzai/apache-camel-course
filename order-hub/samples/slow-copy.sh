#!/bin/sh
# Writes a file slowly, like a big upload: one line every second.
# Usage: sh samples/slow-copy.sh orders/in/big-order.csv
{
  echo "orderId,customer,item,qty"
  for i in 1 2 3 4; do
    sleep 1
    echo "200$i,Ravi,Milk,$i"
  done
} > "$1"
