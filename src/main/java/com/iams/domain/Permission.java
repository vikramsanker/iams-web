package com.iams.domain;

/**
 * Screens a role can be granted. Replaces the old ButtonList / RoleButton tables, which only hid
 * buttons: here every permission is enforced on the server for its URL prefix.
 */
public enum Permission implements Labelled {
    AUDIT_CYCLES("Audit Cycles", Group.AUDIT, "/audit-cycles"),
    AUDIT_PLANS("Audit Plans", Group.AUDIT, "/audit-plans"),
    AUDIT_CHECKLIST("Audit Checklist", Group.AUDIT, "/checklist"),
    STANDARDS("Standards & Criteria", Group.AUDIT, "/standards"),
    CLAUSES("Clauses", Group.AUDIT, "/clauses"),
    REQUIREMENTS("Requirements", Group.AUDIT, "/requirements"),
    CORRECTIVE_ACTIONS("NC Register (all departments)", Group.AUDIT, "/corrective-actions"),
    REPORTS("Reports", Group.AUDIT, "/reports"),
    EMPLOYEES("Employees", Group.CONFIGURATION, "/employees"),
    USERS("User Accounts", Group.CONFIGURATION, "/users"),
    ROLES("Roles", Group.CONFIGURATION, "/roles"),
    ACCESS_RIGHTS("Access Rights", Group.CONFIGURATION, "/access-rights"),
    DEPARTMENTS("Departments", Group.CONFIGURATION, "/departments"),
    FINDING_CATEGORIES("Finding Categories", Group.CONFIGURATION, "/finding-categories"),
    DOCUMENT_CONTROL("SOP Management", Group.CONFIGURATION, "/sop-manage");

    public enum Group {
        AUDIT("Audit Management"), CONFIGURATION("Configuration");
        private final String label;
        Group(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    private final String label;
    private final Group group;
    private final String path;

    Permission(String label, Group group, String path) {
        this.label = label;
        this.group = group;
        this.path = path;
    }

    @Override public String getLabel() { return label; }
    public Group getGroup() { return group; }
    public String getPath() { return path; }
    public String getAuthority() { return "PERM_" + name(); }
}
