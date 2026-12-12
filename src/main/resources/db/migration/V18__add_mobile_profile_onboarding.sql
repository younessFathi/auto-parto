ALTER TABLE files
    ADD COLUMN avatar_owner_user_id BIGINT REFERENCES app_users(id),
    ADD CONSTRAINT files_avatar_owner_chk CHECK (avatar_owner_user_id IS NULL OR avatar_owner_user_id = owner_user_id),
    ADD CONSTRAINT files_avatar_reference_uidx UNIQUE (id, avatar_owner_user_id);
ALTER TABLE files DROP CONSTRAINT files_target_chk;
ALTER TABLE files ADD CONSTRAINT files_target_chk
    CHECK (num_nonnulls(part_request_id, part_listing_id, avatar_owner_user_id) = 1);

ALTER TABLE app_users
    ADD COLUMN mobile_display_name VARCHAR(255) NOT NULL DEFAULT '',
    ADD COLUMN mobile_phone_number VARCHAR(16),
    ADD COLUMN mobile_preferred_language VARCHAR(2) NOT NULL DEFAULT 'en',
    ADD COLUMN mobile_onboarding_role VARCHAR(6),
    ADD COLUMN mobile_profile_completed BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN mobile_store_completed BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN mobile_avatar_file_id BIGINT,
    ADD CONSTRAINT app_users_mobile_language_chk CHECK (mobile_preferred_language IN ('en', 'fr', 'ar')),
    ADD CONSTRAINT app_users_mobile_phone_chk CHECK (mobile_phone_number IS NULL OR mobile_phone_number ~ '^\+[1-9][0-9]{1,14}$'),
    ADD CONSTRAINT app_users_mobile_role_choice_chk CHECK (mobile_onboarding_role IN ('BUYER', 'SELLER')),
    ADD CONSTRAINT app_users_mobile_profile_chk CHECK (
        NOT mobile_profile_completed OR (btrim(mobile_display_name) <> '' AND mobile_onboarding_role IS NOT NULL
                                         AND role = mobile_onboarding_role)
    ),
    ADD CONSTRAINT app_users_mobile_store_step_chk CHECK (NOT mobile_store_completed OR (role = 'SELLER' AND mobile_profile_completed)),
    ADD CONSTRAINT app_users_mobile_completion_chk CHECK (
        provider IS DISTINCT FROM 'clerk-mobile' OR NOT mobile_onboarding_completed OR
        (mobile_profile_completed AND (role = 'BUYER' OR (role = 'SELLER' AND mobile_store_completed)))
    ),
    ADD CONSTRAINT app_users_mobile_avatar_owner_fk FOREIGN KEY (mobile_avatar_file_id, id)
        REFERENCES files(id, avatar_owner_user_id);
-- Existing sensitive app_users/file audit triggers also cover these fields.
-- Avatar metadata is a dedicated owned target; upload creation/finalization is AP-0071.
