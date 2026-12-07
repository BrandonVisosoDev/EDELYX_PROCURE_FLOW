ALTER TABLE approval_steps
    DROP CONSTRAINT approval_steps_purchase_order_id_fkey;

ALTER TABLE approval_steps
    ADD CONSTRAINT fk_approval_steps_purchase_order
    FOREIGN KEY (purchase_order_id) REFERENCES purchase_orders(id);
