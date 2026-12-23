SELECT
  d.d_year AS year
, sum(ss.ss_net_profit) / NULLIF(sum(ss.ss_ext_sales_price), 0) AS margin
FROM
 store_sales ss
  INNER JOIN date_dim d ON
   ss.ss_sold_date_sk = d.d_date_sk
WHERE
  d.d_year = 2001
GROUP BY
  d.d_year