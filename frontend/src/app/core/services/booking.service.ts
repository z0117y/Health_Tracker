import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../environments/environment';

import {
  WellnessClass,
  ClassBooking,
  CoachAvailability,
  Consultation,
  ClassRequest,
  AvailabilityRequest
} from '../models/booking.model';

@Injectable({
  providedIn: 'root'
})
export class BookingService {

  private readonly API_URL =
    `${environment.apiUrl}/api/booking`;

  constructor(private http: HttpClient) {}

  getClasses() {
    return this.http.get<WellnessClass[]>(
      `${this.API_URL}/classes`);
  }

  createClass(request: ClassRequest) {
    return this.http.post<WellnessClass>(
      `${this.API_URL}/classes`, request);
  }

  getMyClasses() {
    return this.http.get<WellnessClass[]>(
      `${this.API_URL}/my-classes`);
  }

  bookClass(classId: number, joinWaitlist: boolean) {
    return this.http.post<ClassBooking>(
      `${this.API_URL}/classes/${classId}/book?joinWaitlist=${joinWaitlist}`,
      {});
  }

  getMyBookings() {
    return this.http.get<ClassBooking[]>(
      `${this.API_URL}/my-bookings`);
  }

  cancelBooking(classId: number) {
    return this.http.post<ClassBooking>(
      `${this.API_URL}/classes/${classId}/cancel`, {});
  }

  getClassBookings(classId: number) {
    return this.http.get<ClassBooking[]>(
      `${this.API_URL}/classes/${classId}/bookings`);
  }

  checkIn(classId: number, bookingId: number) {
    return this.http.post<ClassBooking>(
      `${this.API_URL}/classes/${classId}/check-in/${bookingId}`,
      {});
  }

  addAvailability(request: AvailabilityRequest) {
    return this.http.post<CoachAvailability>(
      `${this.API_URL}/availability`, request);
  }

  getAvailableSlots() {
    return this.http.get<CoachAvailability[]>(
      `${this.API_URL}/availability`);
  }

  getMyAvailability() {
    return this.http.get<CoachAvailability[]>(
      `${this.API_URL}/my-availability`);
  }

  removeAvailability(slotId: number) {
    return this.http.delete<void>(
      `${this.API_URL}/availability/${slotId}`);
  }

  bookConsultation(slotId: number) {
    return this.http.post<Consultation>(
      `${this.API_URL}/consultations/${slotId}`, {});
  }

  getMyConsultations() {
    return this.http.get<Consultation[]>(
      `${this.API_URL}/consultations`);
  }

  addFeedback(consultationId: number, feedback: string) {
    return this.http.put<Consultation>(
      `${this.API_URL}/consultations/${consultationId}/feedback`,
      { feedback });
  }
}
