ALTER TABLE seller_profiles
    ADD COLUMN store_name VARCHAR(200),
    ADD COLUMN store_address VARCHAR(500),
    ADD COLUMN store_latitude NUMERIC(9, 6),
    ADD COLUMN store_longitude NUMERIC(9, 6),
    ADD COLUMN store_place_reference VARCHAR(255),
    ADD COLUMN store_thumbnail_file_id BIGINT,
    ADD COLUMN store_available BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN store_version BIGINT NOT NULL DEFAULT 0,
    ADD CONSTRAINT seller_profiles_store_name_chk
        CHECK (store_name IS NULL OR (btrim(store_name) <> '' AND length(store_name) <= 200)),
    ADD CONSTRAINT seller_profiles_store_address_chk
        CHECK (store_address IS NULL OR (btrim(store_address) <> '' AND length(store_address) <= 500)),
    ADD CONSTRAINT seller_profiles_store_coordinates_pair_chk
        CHECK ((store_latitude IS NULL) = (store_longitude IS NULL)),
    ADD CONSTRAINT seller_profiles_store_latitude_chk
        CHECK (store_latitude IS NULL OR store_latitude BETWEEN -90 AND 90),
    ADD CONSTRAINT seller_profiles_store_longitude_chk
        CHECK (store_longitude IS NULL OR store_longitude BETWEEN -180 AND 180),
    ADD CONSTRAINT seller_profiles_store_place_reference_chk
        CHECK (store_place_reference IS NULL OR length(store_place_reference) BETWEEN 1 AND 255),
    ADD CONSTRAINT seller_profiles_store_version_chk CHECK (store_version >= 0);

ALTER TABLE files
    ADD COLUMN store_owner_user_id BIGINT REFERENCES seller_profiles(user_id),
    ADD CONSTRAINT files_store_owner_chk
        CHECK (store_owner_user_id IS NULL OR owner_user_id = store_owner_user_id),
    ADD CONSTRAINT files_store_reference_uidx UNIQUE (id, store_owner_user_id);

ALTER TABLE files DROP CONSTRAINT files_target_chk;
ALTER TABLE files ADD CONSTRAINT files_target_chk
    CHECK (num_nonnulls(part_request_id, part_listing_id, avatar_owner_user_id, store_owner_user_id) = 1);

ALTER TABLE seller_profiles
    ADD CONSTRAINT seller_profiles_store_thumbnail_owner_fk
        FOREIGN KEY (store_thumbnail_file_id, user_id)
        REFERENCES files(id, store_owner_user_id);
