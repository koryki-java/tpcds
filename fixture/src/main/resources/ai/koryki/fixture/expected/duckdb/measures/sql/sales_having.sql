SELECT
  i.i_category AS category
, sum(ss.ss_ext_sales_price) AS total_sales
FROM
 store_sales ss
  INNER JOIN item i ON
   ss.ss_item_sk = i.i_item_sk
GROUP BY
  i.i_category
HAVING
  sum(ss.ss_ext_sales_price) > 1000000
ORDER BY
  sum(ss.ss_ext_sales_price) DESC