-- ============================================================================
-- CampusPulse: Complete Supabase PostgreSQL Schema, Indexes, Storage & RLS
-- ============================================================================
-- Run this script in your Supabase Dashboard -> SQL Editor.
-- Passwords are NEVER stored in application tables; authentication is handled
-- exclusively by Supabase Auth (auth.users).
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ----------------------------------------------------------------------------
-- 1. CORE TABLES
-- ----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS public.users (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    email TEXT NOT NULL UNIQUE,
    full_name TEXT NOT NULL CHECK (char_length(trim(full_name)) >= 2),
    role TEXT NOT NULL CHECK (role IN ('student', 'admin', 'staff')),
    avatar_url TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.student_profiles (
    user_id UUID PRIMARY KEY REFERENCES public.users(id) ON DELETE CASCADE,
    student_id_number TEXT NOT NULL UNIQUE,
    department TEXT NOT NULL,
    year_of_study INTEGER NOT NULL CHECK (year_of_study BETWEEN 1 AND 8),
    campus_block TEXT,
    phone_number TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.staff_profiles (
    user_id UUID PRIMARY KEY REFERENCES public.users(id) ON DELETE CASCADE,
    employee_id TEXT NOT NULL UNIQUE,
    department TEXT NOT NULL,
    expertise_areas TEXT[] NOT NULL DEFAULT '{}',
    approval_status TEXT NOT NULL DEFAULT 'pending'
        CHECK (approval_status IN ('pending', 'approved', 'rejected')),
    approved_by UUID REFERENCES public.users(id) ON DELETE SET NULL,
    approved_at TIMESTAMPTZ,
    is_available BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.complaints (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ticket_code TEXT NOT NULL UNIQUE DEFAULT ('CMP-' || UPPER(SUBSTRING(REPLACE(gen_random_uuid()::TEXT, '-', ''), 1, 6))),
    student_id UUID NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    title TEXT NOT NULL CHECK (char_length(trim(title)) >= 5),
    description TEXT NOT NULL CHECK (char_length(trim(description)) >= 10),
    category TEXT NOT NULL CHECK (category IN (
        'Infrastructure', 'IT & Wi-Fi', 'Hostel & Dining', 'Electrical',
        'Plumbing', 'Sanitation', 'Security', 'Academics', 'Transport', 'Other'
    )),
    location TEXT NOT NULL,
    priority TEXT NOT NULL DEFAULT 'medium'
        CHECK (priority IN ('low', 'medium', 'high', 'urgent')),
    status TEXT NOT NULL DEFAULT 'submitted'
        CHECK (status IN ('submitted', 'under_review', 'assigned', 'in_progress', 'resolved', 'verified', 'rejected')),
    image_url TEXT,
    ai_suggested_category TEXT,
    ai_confidence REAL,
    ai_summary TEXT,
    duplicate_of_id UUID REFERENCES public.complaints(id) ON DELETE SET NULL,
    similarity_score REAL,
    upvote_count INTEGER NOT NULL DEFAULT 0,
    verified_by UUID REFERENCES public.users(id) ON DELETE SET NULL,
    verified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.complaint_upvotes (
    complaint_id UUID NOT NULL REFERENCES public.complaints(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (complaint_id, user_id)
);

CREATE TABLE IF NOT EXISTS public.assignments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    complaint_id UUID NOT NULL REFERENCES public.complaints(id) ON DELETE CASCADE,
    staff_id UUID NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    assigned_by UUID NOT NULL REFERENCES public.users(id) ON DELETE RESTRICT,
    priority_override TEXT CHECK (priority_override IN ('low', 'medium', 'high', 'urgent')),
    due_date TIMESTAMPTZ,
    notes TEXT,
    status TEXT NOT NULL DEFAULT 'active'
        CHECK (status IN ('active', 'in_progress', 'completed', 'reassigned')),
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS public.complaint_updates (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    complaint_id UUID NOT NULL REFERENCES public.complaints(id) ON DELETE CASCADE,
    actor_id UUID NOT NULL REFERENCES public.users(id) ON DELETE RESTRICT,
    actor_role TEXT NOT NULL CHECK (actor_role IN ('student', 'admin', 'staff')),
    previous_status TEXT,
    new_status TEXT NOT NULL CHECK (new_status IN (
        'submitted', 'under_review', 'assigned', 'in_progress', 'resolved', 'verified', 'rejected'
    )),
    note TEXT NOT NULL,
    attachment_url TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    complaint_id UUID REFERENCES public.complaints(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    message TEXT NOT NULL,
    type TEXT NOT NULL DEFAULT 'status_update'
        CHECK (type IN ('status_update', 'assignment', 'approval', 'verification', 'ai_alert', 'general')),
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ----------------------------------------------------------------------------
-- 2. INDEXES FOR QUERY PERFORMANCE
-- ----------------------------------------------------------------------------

CREATE INDEX IF NOT EXISTS idx_users_role ON public.users(role);
CREATE INDEX IF NOT EXISTS idx_student_profiles_dept ON public.student_profiles(department);
CREATE INDEX IF NOT EXISTS idx_staff_profiles_approval ON public.staff_profiles(approval_status);
CREATE INDEX IF NOT EXISTS idx_staff_profiles_dept ON public.staff_profiles(department);

CREATE INDEX IF NOT EXISTS idx_complaints_student_id ON public.complaints(student_id);
CREATE INDEX IF NOT EXISTS idx_complaints_status ON public.complaints(status);
CREATE INDEX IF NOT EXISTS idx_complaints_category ON public.complaints(category);
CREATE INDEX IF NOT EXISTS idx_complaints_location ON public.complaints(location);
CREATE INDEX IF NOT EXISTS idx_complaints_priority ON public.complaints(priority);
CREATE INDEX IF NOT EXISTS idx_complaints_created_at ON public.complaints(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_complaints_duplicate_of ON public.complaints(duplicate_of_id);

CREATE INDEX IF NOT EXISTS idx_assignments_complaint_id ON public.assignments(complaint_id);
CREATE INDEX IF NOT EXISTS idx_assignments_staff_id ON public.assignments(staff_id);
CREATE INDEX IF NOT EXISTS idx_assignments_status ON public.assignments(status);

CREATE INDEX IF NOT EXISTS idx_complaint_updates_complaint_id ON public.complaint_updates(complaint_id, created_at ASC);
CREATE INDEX IF NOT EXISTS idx_notifications_user_unread ON public.notifications(user_id, is_read, created_at DESC);

-- ----------------------------------------------------------------------------
-- 3. SECURITY-DEFINER ROLE HELPERS (PREVENT RLS RECURSION)
-- ----------------------------------------------------------------------------

CREATE OR REPLACE FUNCTION public.current_user_role()
RETURNS TEXT
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT role FROM public.users WHERE id = auth.uid();
$$;

CREATE OR REPLACE FUNCTION public.is_admin()
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT EXISTS (
        SELECT 1 FROM public.users
        WHERE id = auth.uid() AND role = 'admin'
    );
$$;

CREATE OR REPLACE FUNCTION public.is_approved_staff()
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM public.users u
        JOIN public.staff_profiles sp ON sp.user_id = u.id
        WHERE u.id = auth.uid()
          AND u.role = 'staff'
          AND sp.approval_status = 'approved'
    );
$$;

CREATE OR REPLACE FUNCTION public.is_assigned_staff_for_complaint(p_complaint_id UUID)
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM public.assignments a
        WHERE a.complaint_id = p_complaint_id
          AND a.staff_id = auth.uid()
          AND a.status <> 'reassigned'
    );
$$;

-- ----------------------------------------------------------------------------
-- 4. TRIGGERS: TIMESTAMPS, ROLE INVARIANTS, UPVOTES & AUDIT AUTOMATION
-- ----------------------------------------------------------------------------

CREATE OR REPLACE FUNCTION public.touch_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at := NOW();
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_users_updated_at ON public.users;
CREATE TRIGGER trg_users_updated_at
    BEFORE UPDATE ON public.users
    FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at();

DROP TRIGGER IF EXISTS trg_student_profiles_updated_at ON public.student_profiles;
CREATE TRIGGER trg_student_profiles_updated_at
    BEFORE UPDATE ON public.student_profiles
    FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at();

DROP TRIGGER IF EXISTS trg_staff_profiles_updated_at ON public.staff_profiles;
CREATE TRIGGER trg_staff_profiles_updated_at
    BEFORE UPDATE ON public.staff_profiles
    FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at();

-- Enforce role boundaries on complaint status transitions
CREATE OR REPLACE FUNCTION public.enforce_complaint_rules()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_role TEXT := public.current_user_role();
BEGIN
    NEW.updated_at := NOW();

    IF TG_OP = 'INSERT' THEN
        NEW.student_id := auth.uid();
        NEW.status := 'submitted';
        NEW.verified_by := NULL;
        NEW.verified_at := NULL;
        RETURN NEW;
    END IF;

    -- Admins have full governance, including final verification
    IF v_role = 'admin' THEN
        IF NEW.status = 'verified' AND OLD.status <> 'verified' THEN
            NEW.verified_by := auth.uid();
            NEW.verified_at := NOW();
        END IF;
        RETURN NEW;
    END IF;

    -- Staff can only update assigned complaints and CANNOT self-verify final resolution
    IF v_role = 'staff' THEN
        IF NOT public.is_assigned_staff_for_complaint(OLD.id) THEN
            RAISE EXCEPTION 'Staff can only update complaints assigned to them.';
        END IF;
        IF NEW.status = 'verified' THEN
            RAISE EXCEPTION 'Only administrators can verify final complaint resolution.';
        END IF;
        IF NEW.status NOT IN ('assigned', 'in_progress', 'resolved') THEN
            RAISE EXCEPTION 'Invalid status transition for staff.';
        END IF;
        -- Preserve immutable fields
        NEW.student_id := OLD.student_id;
        NEW.title := OLD.title;
        NEW.description := OLD.description;
        NEW.category := OLD.category;
        NEW.location := OLD.location;
        NEW.verified_by := OLD.verified_by;
        NEW.verified_at := OLD.verified_at;
        RETURN NEW;
    END IF;

    -- Students can only edit title/description/category/location/image while still submitted/under_review
    IF v_role = 'student' THEN
        IF OLD.student_id <> auth.uid() THEN
            RAISE EXCEPTION 'Students can only modify their own complaints.';
        END IF;
        IF OLD.status NOT IN ('submitted', 'under_review') THEN
            RAISE EXCEPTION 'Cannot edit complaint after staff assignment.';
        END IF;
        IF NEW.status <> OLD.status THEN
            RAISE EXCEPTION 'Students cannot change complaint workflow status.';
        END IF;
        NEW.student_id := OLD.student_id;
        NEW.verified_by := OLD.verified_by;
        NEW.verified_at := OLD.verified_at;
        RETURN NEW;
    END IF;

    RAISE EXCEPTION 'Unauthorized complaint modification.';
END;
$$;

DROP TRIGGER IF EXISTS trg_enforce_complaint_rules ON public.complaints;
CREATE TRIGGER trg_enforce_complaint_rules
    BEFORE INSERT OR UPDATE ON public.complaints
    FOR EACH ROW EXECUTE FUNCTION public.enforce_complaint_rules();

-- Enforce that only admins can approve/reject staff registrations
CREATE OR REPLACE FUNCTION public.enforce_staff_approval_rules()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        IF NOT public.is_admin() THEN
            NEW.approval_status := 'pending';
            NEW.approved_by := NULL;
            NEW.approved_at := NULL;
        END IF;
        RETURN NEW;
    END IF;

    IF NOT public.is_admin() THEN
        NEW.approval_status := OLD.approval_status;
        NEW.approved_by := OLD.approved_by;
        NEW.approved_at := OLD.approved_at;
    ELSIF NEW.approval_status <> OLD.approval_status THEN
        NEW.approved_by := auth.uid();
        NEW.approved_at := NOW();
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_enforce_staff_approval ON public.staff_profiles;
CREATE TRIGGER trg_enforce_staff_approval
    BEFORE INSERT OR UPDATE ON public.staff_profiles
    FOR EACH ROW EXECUTE FUNCTION public.enforce_staff_approval_rules();

-- Keep complaint upvote_count synchronized
CREATE OR REPLACE FUNCTION public.sync_upvote_count()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        UPDATE public.complaints
        SET upvote_count = upvote_count + 1
        WHERE id = NEW.complaint_id;
        RETURN NEW;
    ELSIF TG_OP = 'DELETE' THEN
        UPDATE public.complaints
        SET upvote_count = GREATEST(0, upvote_count - 1)
        WHERE id = OLD.complaint_id;
        RETURN OLD;
    END IF;
    RETURN NULL;
END;
$$;

DROP TRIGGER IF EXISTS trg_sync_upvotes ON public.complaint_upvotes;
CREATE TRIGGER trg_sync_upvotes
    AFTER INSERT OR DELETE ON public.complaint_upvotes
    FOR EACH ROW EXECUTE FUNCTION public.sync_upvote_count();

-- Automatically create initial timeline entry & notify admins on new complaint
CREATE OR REPLACE FUNCTION public.handle_new_complaint_events()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    INSERT INTO public.complaint_updates (
        complaint_id, actor_id, actor_role, previous_status, new_status, note
    ) VALUES (
        NEW.id, NEW.student_id, 'student', NULL, 'submitted',
        'Complaint submitted and queued for review.'
    );

    INSERT INTO public.notifications (user_id, complaint_id, title, message, type)
    SELECT
        u.id,
        NEW.id,
        'New Campus Complaint: ' || NEW.ticket_code,
        NEW.title || ' (' || NEW.location || ')',
        'status_update'
    FROM public.users u
    WHERE u.role = 'admin';

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_new_complaint_events ON public.complaints;
CREATE TRIGGER trg_new_complaint_events
    AFTER INSERT ON public.complaints
    FOR EACH ROW EXECUTE FUNCTION public.handle_new_complaint_events();

-- Automatically transition complaint & notify staff/student on assignment
CREATE OR REPLACE FUNCTION public.handle_new_assignment_events()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_complaint public.complaints%ROWTYPE;
BEGIN
    SELECT * INTO v_complaint FROM public.complaints WHERE id = NEW.complaint_id;

    UPDATE public.complaints
    SET status = 'assigned',
        priority = COALESCE(NEW.priority_override, priority)
    WHERE id = NEW.complaint_id;

    INSERT INTO public.complaint_updates (
        complaint_id, actor_id, actor_role, previous_status, new_status, note
    ) VALUES (
        NEW.complaint_id, NEW.assigned_by, 'admin', v_complaint.status, 'assigned',
        COALESCE(NULLIF(trim(NEW.notes), ''), 'Assigned to maintenance specialist.')
    );

    INSERT INTO public.notifications (user_id, complaint_id, title, message, type)
    VALUES (
        NEW.staff_id,
        NEW.complaint_id,
        'New Task Assigned: ' || v_complaint.ticket_code,
        v_complaint.title || ' at ' || v_complaint.location,
        'assignment'
    );

    INSERT INTO public.notifications (user_id, complaint_id, title, message, type)
    VALUES (
        v_complaint.student_id,
        NEW.complaint_id,
        'Staff Assigned to ' || v_complaint.ticket_code,
        'A campus specialist has been assigned to resolve your report.',
        'status_update'
    );

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_new_assignment_events ON public.assignments;
CREATE TRIGGER trg_new_assignment_events
    AFTER INSERT ON public.assignments
    FOR EACH ROW EXECUTE FUNCTION public.handle_new_assignment_events();

-- Automatically notify student/admins when staff or admin logs a status update
CREATE OR REPLACE FUNCTION public.handle_complaint_update_notifications()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_complaint public.complaints%ROWTYPE;
BEGIN
    SELECT * INTO v_complaint FROM public.complaints WHERE id = NEW.complaint_id;

    IF NEW.actor_role IN ('staff', 'admin') AND NEW.new_status IS DISTINCT FROM NEW.previous_status THEN
        INSERT INTO public.notifications (user_id, complaint_id, title, message, type)
        VALUES (
            v_complaint.student_id,
            NEW.complaint_id,
            'Complaint ' || v_complaint.ticket_code || ' Updated',
            'Status changed to ' || REPLACE(NEW.new_status, '_', ' ') || ': ' || NEW.note,
            CASE WHEN NEW.new_status = 'verified' THEN 'verification' ELSE 'status_update' END
        );
    END IF;

    IF NEW.actor_role = 'staff' AND NEW.new_status = 'resolved' THEN
        INSERT INTO public.notifications (user_id, complaint_id, title, message, type)
        SELECT
            u.id,
            NEW.complaint_id,
            'Verification Needed: ' || v_complaint.ticket_code,
            'Staff marked complaint resolved. Please verify final resolution.',
            'verification'
        FROM public.users u
        WHERE u.role = 'admin';
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_complaint_update_notifications ON public.complaint_updates;
CREATE TRIGGER trg_complaint_update_notifications
    AFTER INSERT ON public.complaint_updates
    FOR EACH ROW EXECUTE FUNCTION public.handle_complaint_update_notifications();

-- Notify staff member when admin approves or rejects their registration
CREATE OR REPLACE FUNCTION public.handle_staff_approval_notification()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    IF NEW.approval_status IS DISTINCT FROM OLD.approval_status AND NEW.approval_status IN ('approved', 'rejected') THEN
        INSERT INTO public.notifications (user_id, complaint_id, title, message, type)
        VALUES (
            NEW.user_id,
            NULL,
            'Staff Account ' || INITCAP(NEW.approval_status),
            CASE
                WHEN NEW.approval_status = 'approved' THEN 'Your staff account has been approved by an administrator. You can now access assigned tasks.'
                ELSE 'Your staff registration was declined by an administrator.'
            END,
            'approval'
        );
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_staff_approval_notification ON public.staff_profiles;
CREATE TRIGGER trg_staff_approval_notification
    AFTER UPDATE ON public.staff_profiles
    FOR EACH ROW EXECUTE FUNCTION public.handle_staff_approval_notification();

-- ----------------------------------------------------------------------------
-- 5. PRIVACY-SAFE PUBLIC CAMPUS FEED VIEW (HIDES STUDENT PII)
-- ----------------------------------------------------------------------------

CREATE OR REPLACE VIEW public.campus_complaints_public
WITH (security_invoker = false)
AS
SELECT
    c.id,
    c.ticket_code,
    c.title,
    c.description,
    c.category,
    c.location,
    c.priority,
    c.status,
    c.image_url,
    c.ai_suggested_category,
    c.ai_confidence,
    c.ai_summary,
    c.duplicate_of_id,
    c.similarity_score,
    c.upvote_count,
    c.verified_at,
    c.created_at,
    c.updated_at,
    (c.student_id = auth.uid()) AS is_mine,
    EXISTS (
        SELECT 1 FROM public.complaint_upvotes cu
        WHERE cu.complaint_id = c.id AND cu.user_id = auth.uid()
    ) AS has_upvoted
FROM public.complaints c;

GRANT SELECT ON public.campus_complaints_public TO authenticated;

-- ----------------------------------------------------------------------------
-- 6. ROW LEVEL SECURITY (RLS) POLICIES
-- ----------------------------------------------------------------------------

ALTER TABLE public.users ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.student_profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.staff_profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.complaints ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.complaint_upvotes ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.assignments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.complaint_updates ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.notifications ENABLE ROW LEVEL SECURITY;

-- USERS POLICIES
CREATE POLICY users_select_self_or_admin ON public.users
    FOR SELECT TO authenticated
    USING (id = auth.uid() OR public.is_admin());

-- Allow staff to read basic display names for their assigned tickets? Not needed;
-- Students must NEVER see private info of other students.
CREATE POLICY users_insert_self ON public.users
    FOR INSERT TO authenticated
    WITH CHECK (id = auth.uid());

CREATE POLICY users_update_self_or_admin ON public.users
    FOR UPDATE TO authenticated
    USING (id = auth.uid() OR public.is_admin())
    WITH CHECK (id = auth.uid() OR public.is_admin());

-- STUDENT PROFILES POLICIES (Strictly private to owner and admins)
CREATE POLICY student_profiles_select ON public.student_profiles
    FOR SELECT TO authenticated
    USING (user_id = auth.uid() OR public.is_admin());

CREATE POLICY student_profiles_insert_self ON public.student_profiles
    FOR INSERT TO authenticated
    WITH CHECK (user_id = auth.uid());

CREATE POLICY student_profiles_update_self_or_admin ON public.student_profiles
    FOR UPDATE TO authenticated
    USING (user_id = auth.uid() OR public.is_admin())
    WITH CHECK (user_id = auth.uid() OR public.is_admin());

-- STAFF PROFILES POLICIES
CREATE POLICY staff_profiles_select ON public.staff_profiles
    FOR SELECT TO authenticated
    USING (user_id = auth.uid() OR public.is_admin());

CREATE POLICY staff_profiles_insert_self ON public.staff_profiles
    FOR INSERT TO authenticated
    WITH CHECK (user_id = auth.uid());

CREATE POLICY staff_profiles_update ON public.staff_profiles
    FOR UPDATE TO authenticated
    USING (user_id = auth.uid() OR public.is_admin())
    WITH CHECK (user_id = auth.uid() OR public.is_admin());

-- COMPLAINTS POLICIES
-- Direct table SELECT is restricted:
--   - Students see ONLY their own rows on public.complaints (campus-wide feed uses campus_complaints_public view!)
--   - Staff see ONLY complaints assigned to them
--   - Admins see ALL complaints
CREATE POLICY complaints_select_role_scoped ON public.complaints
    FOR SELECT TO authenticated
    USING (
        public.is_admin()
        OR student_id = auth.uid()
        OR (public.is_approved_staff() AND public.is_assigned_staff_for_complaint(id))
    );

CREATE POLICY complaints_insert_student ON public.complaints
    FOR INSERT TO authenticated
    WITH CHECK (
        student_id = auth.uid()
        AND public.current_user_role() IN ('student', 'admin')
    );

CREATE POLICY complaints_update_role_scoped ON public.complaints
    FOR UPDATE TO authenticated
    USING (
        public.is_admin()
        OR (student_id = auth.uid() AND status IN ('submitted', 'under_review'))
        OR (public.is_approved_staff() AND public.is_assigned_staff_for_complaint(id))
    )
    WITH CHECK (
        public.is_admin()
        OR student_id = auth.uid()
        OR (public.is_approved_staff() AND public.is_assigned_staff_for_complaint(id))
    );

CREATE POLICY complaints_delete_admin_or_early_owner ON public.complaints
    FOR DELETE TO authenticated
    USING (
        public.is_admin()
        OR (student_id = auth.uid() AND status = 'submitted')
    );

-- COMPLAINT UPVOTES POLICIES
CREATE POLICY upvotes_select ON public.complaint_upvotes
    FOR SELECT TO authenticated
    USING (user_id = auth.uid() OR public.is_admin());

CREATE POLICY upvotes_insert_self ON public.complaint_upvotes
    FOR INSERT TO authenticated
    WITH CHECK (user_id = auth.uid());

CREATE POLICY upvotes_delete_self ON public.complaint_upvotes
    FOR DELETE TO authenticated
    USING (user_id = auth.uid());

-- ASSIGNMENTS POLICIES
CREATE POLICY assignments_select ON public.assignments
    FOR SELECT TO authenticated
    USING (
        public.is_admin()
        OR staff_id = auth.uid()
        OR EXISTS (
            SELECT 1 FROM public.complaints c
            WHERE c.id = complaint_id AND c.student_id = auth.uid()
        )
    );

CREATE POLICY assignments_insert_admin ON public.assignments
    FOR INSERT TO authenticated
    WITH CHECK (public.is_admin() AND assigned_by = auth.uid());

CREATE POLICY assignments_update_admin_or_assigned_staff ON public.assignments
    FOR UPDATE TO authenticated
    USING (public.is_admin() OR (public.is_approved_staff() AND staff_id = auth.uid()))
    WITH CHECK (public.is_admin() OR (public.is_approved_staff() AND staff_id = auth.uid()));

-- COMPLAINT UPDATES (PROGRESS HISTORY) POLICIES
CREATE POLICY complaint_updates_select ON public.complaint_updates
    FOR SELECT TO authenticated
    USING (
        public.is_admin()
        OR EXISTS (
            SELECT 1 FROM public.complaints c
            WHERE c.id = complaint_id AND c.student_id = auth.uid()
        )
        OR (public.is_approved_staff() AND public.is_assigned_staff_for_complaint(complaint_id))
    );

CREATE POLICY complaint_updates_insert ON public.complaint_updates
    FOR INSERT TO authenticated
    WITH CHECK (
        actor_id = auth.uid()
        AND (
            public.is_admin()
            OR (public.is_approved_staff() AND public.is_assigned_staff_for_complaint(complaint_id) AND new_status <> 'verified')
            OR EXISTS (
                SELECT 1 FROM public.complaints c
                WHERE c.id = complaint_id AND c.student_id = auth.uid() AND new_status = 'submitted'
            )
        )
    );

-- NOTIFICATIONS POLICIES
CREATE POLICY notifications_select_own ON public.notifications
    FOR SELECT TO authenticated
    USING (user_id = auth.uid() OR public.is_admin());

CREATE POLICY notifications_insert_authenticated ON public.notifications
    FOR INSERT TO authenticated
    WITH CHECK (
        public.is_admin()
        OR user_id = auth.uid()
        OR public.is_approved_staff()
        OR public.current_user_role() = 'student'
    );

CREATE POLICY notifications_update_own ON public.notifications
    FOR UPDATE TO authenticated
    USING (user_id = auth.uid())
    WITH CHECK (user_id = auth.uid());

-- ----------------------------------------------------------------------------
-- 7. SUPABASE STORAGE BUCKET & ACCESS POLICIES
-- ----------------------------------------------------------------------------

INSERT INTO storage.buckets (id, name, public)
VALUES ('complaint-images', 'complaint-images', true)
ON CONFLICT (id) DO NOTHING;

CREATE POLICY complaint_images_public_read ON storage.objects
    FOR SELECT TO authenticated
    USING (bucket_id = 'complaint-images');

CREATE POLICY complaint_images_authenticated_upload ON storage.objects
    FOR INSERT TO authenticated
    WITH CHECK (
        bucket_id = 'complaint-images'
        AND (storage.foldername(name))[1] = auth.uid()::TEXT
    );

CREATE POLICY complaint_images_owner_delete ON storage.objects
    FOR DELETE TO authenticated
    USING (
        bucket_id = 'complaint-images'
        AND (
            (storage.foldername(name))[1] = auth.uid()::TEXT
            OR public.is_admin()
        )
    );
