package com.iams.web.master;

import com.iams.domain.*;
import com.iams.repo.*;
import com.iams.web.crud.*;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.RequestMapping;

import com.iams.security.AdminBootstrap;

@Controller
@RequestMapping("/roles")
public class RoleController extends CrudController<AppRole> {

    private final AppRoleRepository roles;
    private final AppUserRepository users;

    public RoleController(AppRoleRepository roles, AppUserRepository users) {
        super(roles, "Roles", "Role", "/roles");
        this.roles = roles;
        this.users = users;
    }

    @Override protected AppRole newInstance() { return new AppRole(); }
    @Override protected Sort sort() { return Sort.by("name"); }

    @Override protected List<Column<AppRole>> columns() {
        return List.of(
            Column.<AppRole>of("Role", AppRole::getName),
            Column.<AppRole>of("Screens granted", r -> r.getPermissions().size()));
    }

    @Override protected List<Field<AppRole>> fields() {
        return List.of(Field.<AppRole>text("name", "Role name", AppRole::getName).required()
                .help("Choose which screens the role can use under Access Rights."));
    }

    @Override protected void validate(AppRole item, BindingResult result) {
        if (!item.isNew() && AdminBootstrap.ADMIN_ROLE.equals(roles.findNameById(item.getId()))
                && !AdminBootstrap.ADMIN_ROLE.equals(item.getName())) {
            result.rejectValue("name", "fixed", "The Administrator role can't be renamed.");
        }
    }

    @Override protected void beforeDelete(AppRole item) {
        if (AdminBootstrap.ADMIN_ROLE.equals(item.getName())) {
            throw new IllegalStateException("The Administrator role can't be deleted.");
        }
        if (users.existsByRole(item)) {
            throw new IllegalStateException("Some user accounts still have this role. Move them to another role first.");
        }
    }
}
