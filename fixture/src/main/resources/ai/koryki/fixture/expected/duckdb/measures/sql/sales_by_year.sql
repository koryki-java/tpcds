SELECT
  d.d_year AS year
, sum(ss.ss_ext_sales_price) AS total_sales
, sum(ss.ss_net_profit) AS total_profit
, sum(ss.ss_quantity) AS total_quantity
FROM
 store_sales ss
  INNER JOIN date_dim d ON
   ss.ss_sold_date_sk = d.d_date_sk
GROUP BY
  d.d_year