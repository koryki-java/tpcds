# fixture

The test corpus for the **measures** of the TPC-DS catalog, in the layout of the corpus of
[koryki-java/northwind](https://github.com/koryki-java/northwind) (read its `SPEC.md`; the schema `measures` is
described there). Only that schema exists here:

```
queries/kql/measures/<name>.kql                  a query with agg(); `invalid*` ones must be refused
expected/kql/measures/rewrite/<name>.kql         the plain KQL the rewriter returns
expected/kql/measures/provenance/<name>.txt      output column : table.measure
expected/kql/measures/refusal/<name>.txt         why an invalid* query is refused
expected/kql/measures/csv/<name>.csv, .json      result and column types, on DuckDB
expected/duckdb/measures/sql/<name>.sql          the SQL on DuckDB
```

The measures are `catalog/src/main/resources/ai/koryki/duckdb/databases/tpcds/measures.json`. They follow the model
`examples/tpcds_semantic_model.yaml` of Apache Ossie: `total_sales`, `total_profit`, `total_quantity` (store_sales),
and the two ingredients of its multi-dataset metrics: `customers` (customer) and `total_employees` (store).

The goldens are written and checked by the test `ai.koryki.measure.generator.tpcds.AggRewriterFixturesTest` of
[koryki-java/measures](https://github.com/koryki-java/measures) (`./gradlew tpcdsTest`; `-Dfixtures.write=true` writes
them). `./gradlew :fixture:test` here checks the corpus alone.

## Questions, one per chart type

One question in plain English for each chart type of the Financial Times fixtures in
[koryki-java/visualize](https://github.com/koryki-java/visualize)
(`fixtures/src/main/resources/ai/koryki/visualize/fixture/ft`), asked of the TPC-DS sample. The sales run from 1998 to
the first days of 2003; The words are those of the measures in `measures.json`, for store sales: "revenue" is what the customers paid, after
discounts and before tax (`sum(ss_net_paid)`), not "total sales" (`sum(ss_ext_sales_price)`); "tickets", "units sold",
"customers" and "products" are the measures of these names. The questions have not yet
been run through the model.

### Cartesian

| Fixture | Question |
|---|---|
| `cartesian_area` | How did revenue develop month by month in 2001? Show it as an area. |
| `cartesian_area_stacked` | How is the monthly revenue of 2001 made up of the item categories? Show stacked areas. |
| `cartesian_bar` | What was the revenue per item category in 2001? |
| `cartesian_bar_diverging` | By how much did revenue per category change from the second half of 2000 to the second half of 2001? |
| `cartesian_bar_grouped` | What was the average net paid per sales line in each quarter of 2001 for Books, Music and Sports? Put the categories side by side. |
| `cartesian_bar_horizontal` | Show revenue per item category as horizontal bars. |
| `cartesian_bar_horizontal_ordered` | Which ten brands had the highest revenue in 2001? Horizontal bars, the largest first. |
| `cartesian_bar_ordered` | Which ten manufacturers had the highest revenue in 2001? Sorted from largest to smallest. |
| `cartesian_bar_over_time` | What was the revenue per quarter in 2001? |
| `cartesian_bar_paired` | How many tickets were there in 2000 and in 2001 for each of Books, Music and Sports? Horizontal bars, both years side by side. |
| `cartesian_bar_stacked` | What was the revenue per month in 2001, stacked by category? |
| `cartesian_line` | How did revenue run month by month in 2001? |
| `cartesian_lollipop` | How many products are there per category? Show it as a lollipop chart. |
| `cartesian_path` | How do the number of tickets and the average net paid per sales line move together in 2001, month by month as a path? |
| `cartesian_point` | How are quantity and sales price per unit related for sales lines with a unit price above 150? |
| `cartesian_point_sized` | Compare the categories by average unit price and units sold, with revenue as the size of the point. |
| `cartesian_slope` | How did the average net paid per line change from 2000 to 2001 for Books, Music and Sports? |
| `cartesian_smooth` | Is there a trend between unit price and quantity for lines above 150? Show points with a smoothed line. |
| `cartesian_text` | Write the revenue per category into the chart as numbers, without bars. |
| `cartesian_tile` | In which months of 2001 was the revenue of which category especially high? Show category by month as coloured tiles. |
| `cartesian_waterfall` | How much did each category contribute to the change in revenue from 2000 to 2001? Show a waterfall chart. |

### Composite

| Fixture | Question |
|---|---|
| `composite_annotated_band` | What was the revenue per category in 2001, with a threshold line at 3 million? |
| `composite_facet` | How did revenue run month by month in 2001, with a small chart of its own for each category? |
| `composite_facet_grid_stacked` | Show revenue per quarter, stacked by customer gender, and the number of tickets, one panel for each category (Books, Music, Sports) and year (2000, 2001). |
| `composite_facet_two_figures` | How did revenue and the number of tickets develop from 2000 to 2001, one panel each for Books, Music and Sports? |
| `composite_log_scale` | What was the revenue of the thirty brands with the highest revenue? Show points on a logarithmic axis. |
| `composite_temporal_marker` | How did daily revenue run in 2001? Mark the 1st of July. |
| `composite_three_figures` | For each category, show the revenue, the largest net paid of a sales line and the number of tickets in one chart. |
| `composite_two_figures` | What is the revenue per category and what share of the total does each have? |
| `composite_two_figures_marker` | Show revenue and share per category for 2001, with a line at 3 million in revenue. |

### Geo

These four cannot be drawn with this sample: the TPC-DS catalog has neither geometries nor coordinates, only names
(state, country, postal code).

| Fixture | Question |
|---|---|
| `geo_mercator_choropleth` | What is the revenue per customer state? Colour the states on a map. |
| `geo_mercator_points` | Show on a world map the revenue per birth country of the customers as points of different sizes. |
| `geo_miller_points` | How many birth countries do our customers come from, and how many from each? Show points on a world map. |
| `geo_orthographic_points` | Where on the globe were our customers born? Show the count per country as the size of the point. |

### Polar

| Fixture | Question |
|---|---|
| `polar_donut` | What share of the 2001 revenue does each category have? Show a ring. |
| `polar_pie` | How is revenue split by customer gender? Show a pie. |
| `polar_pie_highlighted` | Show revenue per category as a pie with numbers and highlight Electronics and Sports in colour. |
| `polar_pie_with_numbers` | How is revenue split across the categories? A pie with numbers on the slices. |

### Statistics

| Fixture | Question |
|---|---|
| `stat_boxplot` | How does the net paid of the individual sales lines spread within the categories? |
| `stat_density` | How is the net paid of the sales lines distributed? Show a density curve. |
| `stat_heatmap` | Where do the sales lines cluster by unit price and quantity? Show a heatmap. |
| `stat_histogram` | How many sales lines fall into which range of net paid? |
| `stat_violin` | How are the net paid amounts above 5,000 distributed per category? Show violins. |
