-- A :reference_date of CURRENT_DATE will count records between just before midnight last night and 14 days before that.
-- A :reference_date of make_date(2025, 09, 15) will count records from 1st September (2025-09-01 00:00:00.000000) - 14th September inclusive (2025-09-015 00:00:00.000000 is NOT included).

-- Local council user registrations
-- local_council_id might be useful for correlating with analytics (some page urls include the lc id)
SELECT
    lcu.is_manager as is_admin,
    lc.name AS local_council_name,
    lcu.local_council_id AS local_council_id,
    COUNT(*) FILTER (WHERE lcu.created_date < :reference_date )AS total_lc_users,
    COUNT(*) FILTER (WHERE lcu.created_date >= :reference_date - INTERVAL '14 DAYS' AND lcu.created_date < :reference_date) AS new_lc_users_last_2_weeks
FROM
    local_council_user lcu
        JOIN local_council lc ON lcu.local_council_id = lc.id
    -- exclude Bath as this is test data
    WHERE lcu.local_council_id != 2
GROUP BY
    lc.name, lcu.local_council_id, lcu.is_manager
ORDER BY lc.name;
