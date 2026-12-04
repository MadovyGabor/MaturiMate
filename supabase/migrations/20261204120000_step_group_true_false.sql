-- Structure as data instead of display text (content schema v4):
--   * the group (sub-topic or block) of a step is learning_unit.group_title (nullable, one language, like the title);
--   * the meaning of a true/false option is task_option.is_true (nullable, only used by TRUE_FALSE tasks);
--   * a FINAL test is "the closing test of its topic" and may sit on a leaf topic too (its tasks come from the leaf),
--     not only on a parent topic (its tasks come from the topics below).
-- The content pipeline (tools/content-pipeline) checks the rest: at most one FINAL per topic, the last step of a leaf,
-- no group, groups in contiguous runs, exactly one true and one false option in a TRUE_FALSE task.

ALTER TABLE learning_unit ADD COLUMN group_title text;
ALTER TABLE task_option   ADD COLUMN is_true boolean;

-- A topic with sub-topics holds FINAL tests only; a leaf topic holds any unit, FINAL tests included.
CREATE OR REPLACE FUNCTION fn_learning_unit_check_topic() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog, public AS $$
DECLARE
    v_has_children boolean;
BEGIN
    SELECT EXISTS (SELECT 1 FROM public.topic WHERE parent_topic_id = NEW.topic_id) INTO v_has_children;
    IF NEW.practice_kind IS DISTINCT FROM 'FINAL' AND v_has_children THEN
        RAISE EXCEPTION 'topic % has sub-topics; only FINAL tests belong to it', NEW.topic_id;
    END IF;
    RETURN NEW;
END;
$$;

-- fn_topic_check_tree (a topic that holds tasks or non-FINAL units cannot get sub-topics) is unchanged: a leaf that
-- holds only its FINAL test may still get sub-topics, and the test then closes a parent topic, as before.
