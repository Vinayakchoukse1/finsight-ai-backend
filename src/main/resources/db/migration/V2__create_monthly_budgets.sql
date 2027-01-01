CREATE TABLE monthly_budgets (
                                 id BIGSERIAL PRIMARY KEY,
                                 user_id BIGINT NOT NULL,
                                 category VARCHAR(30) NOT NULL,
                                 budget_year INTEGER NOT NULL,
                                 budget_month INTEGER NOT NULL,
                                 limit_amount NUMERIC(19, 2) NOT NULL,
                                 currency VARCHAR(3) NOT NULL,

                                 CONSTRAINT monthly_budgets_user_id_fkey
                                     FOREIGN KEY (user_id) REFERENCES users(id),

                                 CONSTRAINT monthly_budgets_budget_year_check
                                     CHECK (budget_year >= 2000 AND budget_year <= 2100),

                                 CONSTRAINT monthly_budgets_budget_month_check
                                     CHECK (budget_month >= 1 AND budget_month <= 12),

                                 CONSTRAINT monthly_budgets_limit_amount_check
                                     CHECK (limit_amount > 0),

                                 CONSTRAINT uk_monthly_budget_user_category_period
                                     UNIQUE (user_id, category, budget_year, budget_month)
);