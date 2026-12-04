package mate.carsharing.testdata;

import mate.carsharing.dto.rental.RentalCreteDto;
import mate.carsharing.dto.rental.RentalDto;
import mate.carsharing.model.Rental;
import mate.carsharing.model.User;
import java.time.LocalDateTime;
import java.util.List;

public class RentalTestData {
    public static Rental getRental() {
        Rental rental = new Rental();
        rental.setId(1L);
        rental.setCar(CarTestData.getCar());
        rental.setRentalDate(LocalDateTime.now().minusDays(1));
        rental.setActualReturnDate(LocalDateTime.now());
        User user = new User();
        user.setTelegramId(1112L);
        rental.setUser(user);
        return rental;
    }

    public static RentalDto getRentalDto() {
        RentalDto rentalDto = new RentalDto();
        rentalDto.setId(1L);
        rentalDto.setRentalDate(LocalDateTime.now().minusDays(1));
        rentalDto.setReturnDate(LocalDateTime.now().plusDays(1));
        rentalDto.setActualReturnDate(LocalDateTime.now());
        rentalDto.setCar(CarTestData.getCarDto());
        return rentalDto;
    }

    public static RentalCreteDto getRentalCreateDto() {
        RentalCreteDto rentalCreteDto = new RentalCreteDto();
        rentalCreteDto.setCarId(5L);
        rentalCreteDto.setRentalDays(1);
        return rentalCreteDto;
    }

    public static List<Rental> getListRental() {
        Rental rental1 = new Rental();
        User user = new User();
        user.setTelegramId(11111L);
        rental1.setUser(user);
        Rental rental2 = new Rental();
        User user2 = new User();
        user2.setTelegramId(22222L);
        rental2.setUser(user2);
        return List.of(rental1, rental2);
    }

    public static Rental getCompleadRental() {
        Rental rental = new Rental();
        rental.setId(1L);
        rental.setActive(false);
        return rental;
    }
}
