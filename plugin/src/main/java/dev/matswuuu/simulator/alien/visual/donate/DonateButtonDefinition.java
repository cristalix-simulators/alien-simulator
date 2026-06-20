package dev.matswuuu.simulator.alien.visual.donate;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.UUID;

@Data
public class DonateButtonDefinition {

    @Min(1)
    private int price;
    @Min(0)
    private double discount;
    @Size(min = 2, max = 2)
    private double[] size;
    @NotBlank
    private String location;
    @NotBlank
    private String donateItemId;

}
