#!/bin/sh
# Posts several orders of one customer to the order API, one after the other.
# Usage: sh samples/post-orders.sh 12 Asha 3001
#        12 orders of the customer Asha, with the ids 3001 to 3012
count=$1
customer=$2
first=$3
i=0
while [ $i -lt $count ]; do
  curl -s -X POST localhost:8080/api/orders -H "Content-Type: application/json" \
    -d "{\"id\": \"$((first + i))\", \"customer\": \"$customer\", \"country\": \"IN\", \"amount\": 100.0}"
  echo
  i=$((i + 1))
done
