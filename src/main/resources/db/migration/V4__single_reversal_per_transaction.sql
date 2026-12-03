-- A transaction can be reversed at most once. Enforced in the database so two
-- concurrent reversal requests cannot both succeed.
create unique index uq_transactions_single_reversal
    on transactions (reversal_of)
    where reversal_of is not null;
