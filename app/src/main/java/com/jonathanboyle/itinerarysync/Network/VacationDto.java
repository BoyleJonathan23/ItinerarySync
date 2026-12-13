package com.jonathanboyle.itinerarysync.Network;

public class VacationDto {
    private Long id;
    private String title;
    private String hotel;
    private String startDate;
    private String endDate;

    public VacationDto() {}

    public VacationDto(Long id, String title, String hotel, String startDate, String endDate) {
        this.id = id;
        this.title = title;
        this.hotel = hotel;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public Long getId() {return id;}
    public void setId(Long id) {this.id = id;}

    public String getTitle() {return title;}
    public void setTitle(String title) {this.title = title;}

    public String getHotel() {return hotel;}
    public void setHotel(String hotel) {this.hotel = hotel;}

    public String getStartDate() {return startDate;}
    public void setStartDate(String startDate) {this.startDate = startDate;}

    public String getEndDate() {return endDate;}
    public void setEndDate(String endDate) {this.endDate = endDate;}
}
