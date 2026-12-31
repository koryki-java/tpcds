# koryki tpcds catalog

```
src/main/resources/ai/koryki/duckdb/databases/tpcds/
    db.json                 physical schema: tables, columns, DuckDB types, keys, relations
    measures.json           the measures of the tables
    model/en/model.json     semantic layer: entities, attributes, links
    model/<language>/model.json     the same names, with labels, comments and descriptions in that language
    model/<language>/measures.json  labels and descriptions of the measures in that language
```

`<language>` is `de` (German), `es` (Spanish), `fr` (French), `it` (Italian) or `pt` (Portuguese as written in
Brazil).

The path is the classpath path `CatalogLoader` looks under. It is per dialect (`duckdb`) because
`db.json` carries DuckDB's type names.

## Names in the model

The names are the same in every language, so one query works in all; only the words around them
are translated.

- **Entities** are the tables: `store_sales`, `date_dim`, `customer`, ...
- **Attributes** drop the table prefix: `ss_sold_date_sk` is `sold_date_sk` of `store_sales`. The
  physical name stays in `column`.
- **Links** are named after the role of the foreign key and are shared across tables: `sold_date`
  joins store, catalog and web sales to `date_dim`; `bill_customer` and `ship_customer` are the two
  customers of an order; `sale` joins a return to its sale on item and ticket/order number.
  Several roles can lead to the same dimension, so a query names the role it means.
- **The weekend is Friday and Saturday.** `weekend` (`d_weekend`) is `Y` on these two days, because the
  data generator dsdgen marks the days 5 and 6 while it counts from 0 for Sunday. The data stays as TPC-DS
  generates it; the column comments say so. TPC-DS's own query 46 takes Saturday and Sunday, by `d_dow`.

## Paths over several tables

Transitive joins are chains of single links, e.g. `store_sales` to `customer` to
`customer_address`. The sale row also holds its own address (`addr`, the address at the time of
the purchase), which can differ from the customer's current one (`current_addr`).
