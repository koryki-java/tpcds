SELECT
  i.i_brand AS brand
, sum(ss.ss_ext_sales_price) AS total_sales
FROM
 store_sales ss
  INNER JOIN item i ON
   ss.ss_item_sk = i.i_item_sk
WHERE
  i.i_category = 'Music'
GROUP BY
  i.i_brand
ORDER BY
  sum(ss.ss_ext_sales_price) DESC
FETCH FIRST 10 ROWS ONLY