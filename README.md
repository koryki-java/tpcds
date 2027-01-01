# koryki tpcds

The TPC-DS decision-support schema as a koryki sample database: the physical schema (`db.json`)
and the semantic layer (`model.json`) of the DuckDB flavour, written for testing SQL/KQL query
engines against a wide, snowflake-shaped schema.

| Module | Holds | Consumed as |
|---|---|---|
| [`catalog`](catalog/README.md) | `db.json` and `model.json` (English, German, French, Spanish, Italian, Portuguese) of the TPC-DS database for DuckDB | Maven artifact `ai.koryki.tpcds:koryki-tpcds-catalog` |
| `duckdb` | the prebuilt `tpcds.duckdb`: a customer sample of scale factor 1 (about 35 MB) | Maven artifact `ai.koryki.tpcds:koryki-tpcds-duckdb` |
| [`fixture`](fixture/README.md) | queries and expected results for the measures of the catalog, and example questions | read from a checkout by [koryki-java/measure](https://github.com/koryki-java/measure) |

## The Database

24 tables: seven fact tables (store, catalog and web sales and returns, plus inventory) and 17
dimensions. The `duckdb` module carries **a customer sample of scale factor 1**: every 29th customer (about
3,400) with everything they bought (about 99,000 store sales lines, 48,000 catalog and 25,000 web sales lines),
and inventory every 28 days. The other dimensions are whole (12 stores, 5 warehouses, 6 call centers, 18,000
items), except customer_demographics, which keeps the rows some table refers to. About 35 MB, 17 MB inside the
jar: small enough to travel in a jar and an image, large enough for grouped questions to have something to group.

Why not a smaller scale factor: below 1, `dsdgen` shrinks the dimensions too, and at 0.1 there is
a single store, warehouse and call center, so every question per store has one row. The sample
keeps a ticket or order whole and every return with its sale. A ship-to, returning or refunded customer outside
the sample becomes the nearest sampled one. The sample is cut from the scale factor 1 file, deterministically:

```bash
scripts/restore-data.sh                  # data/sf1/tpcds.duckdb, the source (once)
./gradlew :duckdb:updateDatabase         # rebuild the committed file from it
./gradlew :duckdb:updateDatabase -Pkoryki.tpcds.sample.every=10 -Pkoryki.tpcds.sample.inventoryDays=7
```

`restore-data.sh` needs the network once, for DuckDB's `tpcds` extension; reading the committed file needs none.
The full data set lives in the git-ignored `data/` directory (`scripts/restore-data.sh [scale factor]`, about
315 MB at scale factor 1) and is never committed.

The generated tables have **no declared keys**. The catalog supplies them: primary keys, 104
foreign keys from surrogate keys (`*_sk`) to dimensions, and three composite ones from each returns
table to its sales table (item plus ticket or order number).

See [NOTICE](NOTICE) for the TPC-DS attribution, [CHANGELOG](CHANGELOG.md) for what changed and
[SECURITY](SECURITY.md) to report a vulnerability.
