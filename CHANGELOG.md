# Changelog

All notable changes to this project are documented here.

## [Unreleased]

## [0.6.0] - 2027-01-01

For `koryki-core` 0.6.0.

### Changed

- **Breaking:** each table in `db.json` states its key as `primaryKey`, a list of columns, and `pkPos` at the
  columns is gone. A koryki-core that does not know `primaryKey` ignores it without a message and sees no key.
- **Breaking:** the database is a customer sample of scale factor 1 (every 29th customer with everything they
  bought) instead of scale factor 0.1. Every result differs. It has 12 stores, 5 warehouses and 6 call centers,
  where 0.1 had one of each.
- `inventory.units_on_hand` is the average per inventory count, no longer added up over the counts.

### Added

- 33 measures, for the sales and returns of all three channels, products, promotions and stores.
- `uniqueKeys`, `businessKey` and `nameColumns`: which columns are unique, which thing a row is about and which
  column names it.
- The catalog in German, French, Spanish, Italian and Portuguese. The names stay English.
- Example questions in [fixture/README.md](fixture/README.md).

### Fixed

- 16 statements about columns that can be empty, and wrong column comments.
- The comments say that the weekend of TPC-DS is Friday and Saturday.

## [0.5.0]

First release: the TPC-DS schema as a koryki catalog (`koryki-tpcds-catalog`) and as a DuckDB database
(`koryki-tpcds-duckdb`).
