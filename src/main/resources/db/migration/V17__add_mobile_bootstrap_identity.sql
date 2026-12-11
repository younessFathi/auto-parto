ALTER TABLE app_users DROP CONSTRAINT app_users_role_chk;
ALTER TABLE app_users
    ADD CONSTRAINT app_users_role_chk CHECK (role IN ('BUYER', 'SELLER', 'ADMIN', 'UNASSIGNED')),
    ADD COLUMN mobile_onboarding_completed BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN mobile_version BIGINT NOT NULL DEFAULT 0 CHECK (mobile_version >= 0),
    ADD CONSTRAINT app_users_mobile_bootstrap_chk CHECK (
        role <> 'UNASSIGNED' OR
        (provider IS NOT NULL AND provider = 'clerk-mobile' AND email IS NULL AND NOT mobile_onboarding_completed)
    ),
    ADD CONSTRAINT app_users_mobile_provider_chk CHECK (
        provider IS DISTINCT FROM 'clerk-mobile' OR
        (provider_subject ~ '^[A-Za-z0-9_-]{43}$' AND email IS NULL AND role IN ('UNASSIGNED', 'BUYER', 'SELLER'))
    );
-- Reuse app_users_provider_subject_uidx. No caller-controlled email linking or provider admin role.
