-- 配置不再归属某个模型，并去掉默认标记和系统提示词。
ALTER TABLE ai_model_config DROP FOREIGN KEY fk_ai_model_config_model;
ALTER TABLE ai_model_config DROP INDEX idx_ai_model_config_model_id;
ALTER TABLE ai_model_config
  DROP COLUMN model_id,
  DROP COLUMN system_prompt,
  DROP COLUMN is_default;
