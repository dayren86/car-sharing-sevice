package mate.carsharing.testdata;

import mate.carsharing.model.Rental;
import mate.carsharing.model.Role;
import mate.carsharing.model.User;
import java.util.Set;

public class UserTestData {
    public static User getUserIsActiveRental() {
        User user = new User();
        user.setId(1L);
        Rental rental = RentalTestData.getRental();
        rental.setActive(true);
        user.setRentals(Set.of(rental));
        Role role = new Role();
        role.setRoleName(Role.RoleName.CUSTOMER);
        user.setUserRole(Set.of(role));
        return user;
    }

    public static User getUser() {
        User user = new User();
        user.setId(1L);
        user.setFirstName("ned");
        user.setLastName("ned");
        Role role = new Role();
        role.setRoleName(Role.RoleName.MANAGER);
        user.setUserRole(Set.of(role));
        return user;
    }
}
