package mate.carsharing.testdata;

import mate.carsharing.dto.car.CarDto;
import mate.carsharing.dto.car.CreateNewCarDto;
import mate.carsharing.model.Car;
import java.math.BigDecimal;

public class CarTestData {
    public static CreateNewCarDto getNewCarDto() {
        CreateNewCarDto car = new CreateNewCarDto();
        car.setBrand("Toyota");
        car.setModel("Rav4");
        car.setTypeCar(Car.TypeCar.SUV);
        car.setInventory(5);
        car.setDailyFee(BigDecimal.valueOf(30.00));
        return car;
    }

    public static CarDto getCarDto() {
        CarDto car = new CarDto();
        car.setId(5L);
        car.setBrand("Toyota");
        car.setModel("Rav4");
        car.setTypeCar(Car.TypeCar.SUV);
        car.setInventory(5);
        car.setDailyFee(BigDecimal.valueOf(30.00));
        return car;
    }

    public static Car getCar() {
        Car car = new Car();
        car.setId(1L);
        car.setBrand("Skoda");
        car.setModel("Karoq");
        car.setTypeCar(Car.TypeCar.SUV);
        car.setInventory(5);
        car.setDailyFee(BigDecimal.valueOf(30.50));
        return car;
    }

    public static CarDto getCarDtoFromDb() {
        CarDto car = new CarDto();
        car.setBrand("Skoda");
        car.setModel("Karoq");
        car.setTypeCar(Car.TypeCar.SUV);
        car.setInventory(5);
        car.setDailyFee(BigDecimal.valueOf(30.50));
        return car;
    }

    public static Car getCarNegativeInventory() {
        Car car = new Car();
        car.setId(1L);
        car.setBrand("Skoda");
        car.setModel("Karoq");
        car.setTypeCar(Car.TypeCar.SUV);
        car.setInventory(0);
        car.setDailyFee(BigDecimal.valueOf(30.50));
        return car;
    }
}
