# koryki tpcds

The TPC-DS decision-support schema as a koryki sample database: the physical schema (`db.json`)
and the semantic layer (`model.json`) of the DuckDB flavour, written for testing SQL/KQL query
engines against a wide, snowflake-shaped schema.

| Module | Holds | Consumed as |
|---|---|---|
| [`catalog`](catalog/README.md) | `db.json` and `model.json` (English, German, French, Spanish, Italian, Portuguese) of the TPC-DS database for DuckDB | Maven artifact `ai.koryki.tpcds:koryki-tpcds-catalog` |
| `duckdb` | the prebuilt `tpcds.duckdb`: scale factor 1 with every dimension whole and a sample of the facts (about 35 MB) | Maven artifact `ai.koryki.tpcds:koryki-tpcds-duckdb` |

## The Database

24 tables: seven fact tables (store, catalog and web sales and returns, plus inventory) and 17
dimensions. The `duckdb` module carries **scale factor 1 with every dimension whole and a sample of
the facts**: every 29th ticket and order (about 99,000 store sales lines), 12 stores, 5
warehouses, 6 call centers, 100,000 customers, 18,000 items, inventory every 28 days. About 35 MB,
17 MB inside the jar: small enough to travel in a jar and an image, large enough for grouped
questions to have something to group.

Why not a smaller scale factor: below 1, `dsdgen` shrinks the dimensions too, and at 0.1 there is
a single store, warehouse and call center, so every question per store has one row. The sample
keeps a ticket or order whole and every return with its sale; customer_demographics keeps the rows
some table refers to. It is cut from the scale factor 1 file, deterministically:

```bash
scripts/restore-data.sh                  # data/sf1/tpcds.duckdb, the source (once)
./gradlew :duckdb:updateDatabase         # rebuild the committed file from it
./gradlew :duckdb:updateDatabase -Pkoryki.tpcds.sample.every=10 -Pkoryki.tpcds.sample.inventoryDays=7
```

`restore-data.sh` fetches DuckDB's `tpcds` extension once; reading the committed file needs no network. A
file beyond this size does not belong in this repository. The standard data set lives in the
git-ignored `data/` directory and is recreated by script on any machine:

```bash
scripts/restore-data.sh        # data/sf1/tpcds.duckdb, scale factor 1 (about 315 MB file)
scripts/restore-data.sh 10     # another scale factor
```

The generated tables have **no declared keys**. The catalog supplies them: primary keys, 104
foreign keys from surrogate keys (`*_sk`) to dimensions, and three composite ones from each returns
table to its sales table (item plus ticket or order number).

## Architecture: where the data lives

Three places, by size, and nothing large is ever committed:

| What | Where | Size |
|---|---|---|
| catalog (`db.json`, `model.json`) and the sampled database | the two jars, from Maven | 35 MB |
| scale factor 1 database | `data/sf1/tpcds.duckdb` locally (git-ignored); a Cloud Storage bucket in production | 315 MB |
| the service | one Cloud Run service per application (`koryki-java/demosrv`), which opens whichever file it is told to | |

```
scripts/restore-data.sh  ->  data/sf1/tpcds.duckdb  --gcloud storage cp-->  gs://<bucket>/tpcds/sf1/
                                                                                  |  Cloud Run volume (GCS FUSE),
                                                                                  |  read-only, same region
                                                                                  v
                                        demosrv/tpcds   TPCDS_DATABASE_PATH=/mnt/data/tpcds/sf1/tpcds.duckdb
```

- **Restore.** `data/` is recreated by `scripts/restore-data.sh`; `dsdgen` is deterministic, so every machine
  and the bucket hold the same bytes.
- **Upload.** `./gradlew :duckdb:printUploadCommands -Pbucket=<bucket>` prints the `gcloud` commands (bucket,
  copy, volume flags, env var) and runs none of them.
- **Serve.** Cloud Run mounts the bucket as a read-only volume (Cloud Storage FUSE) and the service opens the
  file in place, read-only. It is not copied: Cloud Run's writable disk is in memory and would count
  against the instance's memory. With `TPCDS_DATABASE_PATH` unset the service uses the database in the jar,
  so a local run and the tests need no bucket. Set and missing, it does not start: a silent fallback would
  answer from the wrong data.
- **Why a bucket and not Filestore.** Filestore is an NFS server with a minimum of about 1 TiB and a
  matching price; a bucket holding a file this size costs cents. Same region as the service (us-central1).
- **If reads over FUSE are too slow**, copy the file to local disk at start (about 315 MB of instance memory)
  or export the tables as Parquet. Measure first.

## How the catalog was made

Extracted with the introspection of `incubator/ingest` (`JdbcSchemaReader`, `SchemaModelBuilder`)
by `incubator/tpcds`, which adds what DuckDB does not declare:

- keys, derived from the column naming and **checked against the data** (no foreign key value
  misses its target);
- the wording, since then edited in the files themselves: `db.json` and `model/en/model.json` say the
  same in English, `model.json` and `measures.json` under `model/<language>/` say it in the other languages.
  `CatalogWordingTest` holds them together.

See [NOTICE](NOTICE) for the TPC-DS attribution.
