/*
 * Copyright 2025-2026 Johannes Zemlin
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package ai.koryki.tpcds.duckdb;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

/**
 * Builds the committed {@code tpcds.duckdb} from the scale factor 1 database: a sample of the
 * customers with all they bought, every other dimension whole. Run through the {@code
 * buildDatabase} and {@code updateDatabase} tasks; the source is {@code data/sf1/tpcds.duckdb} from
 * {@code scripts/restore-data.sh}.
 *
 * <p>Why not a smaller scale factor: below 1, dsdgen shrinks the dimensions too, and in steps. At
 * 0.1 there is one store, one warehouse and one call center, so every question per store, per
 * warehouse or per call center has a single row. Here stores, warehouses, call centers, items and
 * dates stay those of scale factor 1.
 *
 * <p>Why customers and not tickets: a sample of tickets keeps every customer but cuts what each one
 * bought to a fraction, so questions about repeat customers or customers in several channels lose
 * their answers. A sample of customers keeps each kept customer's history whole.
 *
 * <ul>
 *   <li>a ticket or an order is kept whole, with all its lines, when its customer is in the sample
 *       ({@code customer_sk % every = 0}); one without a customer is kept by its number ({@code
 *       number % every = 0}), so anonymous sales keep their share;
 *   <li>returns are kept with their sale, by ticket or order number;
 *   <li>customer keeps the sampled customers. dsdgen draws ship-to, returning and refunded
 *       customers at random from all customers; a reference to one outside the sample is moved to
 *       the nearest sampled customer ({@code sk - sk % every}), so it stays another customer and no
 *       relation of the catalog is left without its target;
 *   <li>inventory keeps one weekly count in {@code inventoryDays / 7}, every item in every
 *       warehouse on those dates;
 *   <li>customer_demographics, 1.9 million rows of every combination, keeps the rows some table
 *       refers to.
 * </ul>
 *
 * <p>Deterministic: the same source and the same parameters give the same rows.
 */
public final class SampleDatabase {

    /** Tables copied whole. */
    private static final List<String> DIMENSIONS =
            List.of(
                    "call_center",
                    "catalog_page",
                    "customer_address",
                    "date_dim",
                    "household_demographics",
                    "income_band",
                    "item",
                    "promotion",
                    "reason",
                    "ship_mode",
                    "store",
                    "time_dim",
                    "warehouse",
                    "web_page",
                    "web_site");

    /** Every column that refers to customer. */
    private static final List<String> CUSTOMER_REFERENCES =
            List.of(
                    "store_sales.ss_customer_sk",
                    "store_returns.sr_customer_sk",
                    "catalog_sales.cs_bill_customer_sk",
                    "catalog_sales.cs_ship_customer_sk",
                    "catalog_returns.cr_refunded_customer_sk",
                    "catalog_returns.cr_returning_customer_sk",
                    "web_sales.ws_bill_customer_sk",
                    "web_sales.ws_ship_customer_sk",
                    "web_returns.wr_refunded_customer_sk",
                    "web_returns.wr_returning_customer_sk",
                    "web_page.wp_customer_sk");

    /** Every column of a table that refers to customer_demographics. */
    private static final List<String> DEMOGRAPHICS_REFERENCES =
            List.of(
                    "customer.c_current_cdemo_sk",
                    "store_sales.ss_cdemo_sk",
                    "store_returns.sr_cdemo_sk",
                    "catalog_sales.cs_bill_cdemo_sk",
                    "catalog_sales.cs_ship_cdemo_sk",
                    "catalog_returns.cr_refunded_cdemo_sk",
                    "catalog_returns.cr_returning_cdemo_sk",
                    "web_sales.ws_bill_cdemo_sk",
                    "web_sales.ws_ship_cdemo_sk",
                    "web_returns.wr_refunded_cdemo_sk",
                    "web_returns.wr_returning_cdemo_sk");

    private SampleDatabase() {}

    /** {@code <source database> <target database> <every> <inventory days>} */
    public static void main(String[] args) throws IOException, SQLException {
        if (args.length != 4) {
            throw new IllegalArgumentException(
                    "usage: SampleDatabase <source database> <target database> <every> <inventory days>");
        }
        build(
                Path.of(args[0]),
                Path.of(args[1]),
                Integer.parseInt(args[2]),
                Integer.parseInt(args[3]));
    }

    public static void build(Path source, Path target, int every, int inventoryDays)
            throws IOException, SQLException {
        if (!Files.isRegularFile(source)) {
            throw new IllegalArgumentException(
                    source
                            + " is missing: run scripts/restore-data.sh, which builds it with dsdgen");
        }
        if (every < 1 || inventoryDays < 7 || inventoryDays % 7 != 0) {
            throw new IllegalArgumentException(
                    "every must be at least 1, inventory days a multiple of 7 (the counts are weekly)");
        }
        // DuckDB would open an existing file and fail on the first CREATE TABLE.
        Files.deleteIfExists(target);
        Files.deleteIfExists(Path.of(target + ".wal"));
        Files.createDirectories(target.toAbsolutePath().getParent());

        try (Connection connection =
                        DriverManager.getConnection("jdbc:duckdb:" + target.toAbsolutePath());
                Statement s = connection.createStatement()) {
            s.execute(
                    "ATTACH '"
                            + source.toAbsolutePath().toString().replace("'", "''")
                            + "' AS src (READ_ONLY)");
            facts(s, "store_sales", "ss_ticket_number", "ss_customer_sk", every);
            facts(s, "catalog_sales", "cs_order_number", "cs_bill_customer_sk", every);
            facts(s, "web_sales", "ws_order_number", "ws_bill_customer_sk", every);
            returns(s, "store_returns", "sr_ticket_number", "store_sales", "ss_ticket_number");
            returns(s, "catalog_returns", "cr_order_number", "catalog_sales", "cs_order_number");
            returns(s, "web_returns", "wr_order_number", "web_sales", "ws_order_number");
            s.execute(
                    "CREATE TABLE inventory AS SELECT * FROM src.inventory WHERE (inv_date_sk - "
                            + "(SELECT min(inv_date_sk) FROM src.inventory)) % "
                            + inventoryDays
                            + " = 0");
            for (String table : DIMENSIONS) {
                s.execute("CREATE TABLE " + table + " AS SELECT * FROM src." + table);
            }
            // dsdgen draws ship-to, returning and refunded customers at random from all customers;
            // one outside the sample becomes the nearest sampled customer, still another customer
            for (String reference : CUSTOMER_REFERENCES) {
                String[] tc = reference.split("\\.");
                s.execute(
                        "UPDATE "
                                + tc[0]
                                + " SET "
                                + tc[1]
                                + " = greatest("
                                + tc[1]
                                + " - "
                                + tc[1]
                                + " % "
                                + every
                                + ", "
                                + every
                                + ") WHERE "
                                + tc[1]
                                + " % "
                                + every
                                + " <> 0");
            }
            s.execute(
                    "CREATE TABLE customer AS SELECT * FROM src.customer WHERE c_customer_sk % "
                            + every
                            + " = 0");
            StringBuilder referenced = new StringBuilder();
            for (String reference : DEMOGRAPHICS_REFERENCES) {
                String[] tc = reference.split("\\.");
                referenced
                        .append(referenced.isEmpty() ? "" : " UNION ")
                        .append("SELECT ")
                        .append(tc[1])
                        .append(" FROM ")
                        .append(tc[0]);
            }
            s.execute(
                    "CREATE TABLE customer_demographics AS SELECT * FROM src.customer_demographics"
                            + " WHERE cd_demo_sk IN ("
                            + referenced
                            + ")");
            s.execute("DETACH src");
            // One block of free pages per table otherwise stays in the file.
            s.execute("CHECKPOINT");
        }
    }

    /** Whole tickets or orders: those of a sampled customer, or without one, by number. */
    private static void facts(Statement s, String table, String number, String customer, int every)
            throws SQLException {
        s.execute(
                "CREATE TABLE "
                        + table
                        + " AS SELECT * FROM src."
                        + table
                        + " WHERE "
                        + number
                        + " IN (SELECT "
                        + number
                        + " FROM src."
                        + table
                        + " GROUP BY "
                        + number
                        + " HAVING coalesce(max("
                        + customer
                        + ") % "
                        + every
                        + ", "
                        + number
                        + " % "
                        + every
                        + ") = 0)");
    }

    /** The returns of the kept sales. */
    private static void returns(
            Statement s, String table, String number, String sales, String salesNumber)
            throws SQLException {
        s.execute(
                "CREATE TABLE "
                        + table
                        + " AS SELECT * FROM src."
                        + table
                        + " WHERE "
                        + number
                        + " IN (SELECT "
                        + salesNumber
                        + " FROM "
                        + sales
                        + ")");
    }
}
