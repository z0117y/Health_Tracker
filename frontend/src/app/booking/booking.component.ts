import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Observable, forkJoin } from 'rxjs';

import { BookingService } from '../core/services/booking.service';
import { AuthService } from '../core/services/auth.service';

import {
  WellnessClass,
  ClassBooking,
  CoachAvailability,
  Consultation,
  ClassRequest,
  AvailabilityRequest
} from '../core/models/booking.model';

@Component({
  selector: 'app-booking',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './booking.component.html'
})
export class BookingComponent implements OnInit {

  role: string | null;

  classes: WellnessClass[] = [];
  bookings: ClassBooking[] = [];
  participants: ClassBooking[] = [];
  slots: CoachAvailability[] = [];
  consultations: Consultation[] = [];

  selectedClassId: number | null = null;

  feedback: Record<number, string> = {};

  message = '';
  error = '';
  busy = false;

  classForm: ClassRequest = {
    title: '',
    description: '',
    startTime: '',
    endTime: '',
    capacity: 10
  };

  availabilityForm: AvailabilityRequest = {
    startTime: '',
    endTime: ''
  };

  constructor(
    private bookingService: BookingService,
    private authService: AuthService
  ) {
    this.role = this.authService.getRole();
  }

  ngOnInit(): void {
    this.refresh();
  }

  refresh(): void {

    if (this.role === 'COACH') {

      forkJoin({
        classes: this.bookingService.getMyClasses(),
        slots: this.bookingService.getMyAvailability(),
        consultations: this.bookingService.getMyConsultations()
      }).subscribe({
        next: result => {
          this.classes = result.classes;
          this.slots = result.slots;
          this.consultations = result.consultations;

          if (this.selectedClassId !== null) {
            this.viewBookings(this.selectedClassId);
          }
        },
        error: err => this.showError(err)
      });

    } else if (this.role === 'USER') {

      forkJoin({
        classes: this.bookingService.getClasses(),
        bookings: this.bookingService.getMyBookings(),
        slots: this.bookingService.getAvailableSlots(),
        consultations: this.bookingService.getMyConsultations()
      }).subscribe({
        next: result => {
          this.classes = result.classes;
          this.bookings = result.bookings;
          this.slots = result.slots;
          this.consultations = result.consultations;
        },
        error: err => this.showError(err)
      });
    }
  }

  createClass(): void {
    this.run(
      this.bookingService.createClass(this.classForm),
      'Class created successfully.'
    );
  }

  bookClass(item: WellnessClass): void {

    this.run(
      this.bookingService.bookClass(
        item.id, item.availableSpots === 0),
      result => 'Booking status: ' + result.status
    );
  }

  cancelBooking(classId: number): void {
    this.run(
      this.bookingService.cancelBooking(classId),
      'Booking cancelled.'
    );
  }

  viewBookings(classId: number): void {

    this.selectedClassId = classId;

    this.bookingService.getClassBookings(classId)
      .subscribe({
        next: result => {
          if (this.selectedClassId === classId) {
            this.participants = result;
          }
        },
        error: err => this.showError(err)
      });
  }

  checkIn(bookingId: number): void {

    if (this.selectedClassId === null) return;

    this.run(
      this.bookingService.checkIn(
        this.selectedClassId, bookingId),
      'Attendance recorded.'
    );
  }

  addAvailability(): void {
    this.run(
      this.bookingService.addAvailability(this.availabilityForm),
      'Availability added successfully.'
    );
  }

  removeAvailability(slotId: number): void {
    this.run(
      this.bookingService.removeAvailability(slotId),
      'Availability removed.'
    );
  }

  bookConsultation(slotId: number): void {
    this.run(
      this.bookingService.bookConsultation(slotId),
      'Consultation booked successfully.'
    );
  }

  addFeedback(consultationId: number): void {

    this.run(
      this.bookingService.addFeedback(
        consultationId,
        this.feedback[consultationId] || ''),
      'Feedback saved successfully.'
    );
  }

  private run<T>(
    request: Observable<T>,
    success: string | ((result: T) => string)
  ): void {

    this.message = '';
    this.error = '';
    this.busy = true;

    request.subscribe({
      next: result => {

        this.message = typeof success === 'string'
          ? success
          : success(result);

        this.busy = false;
        this.refresh();
      },

      error: err => {
        this.busy = false;
        this.showError(err);
        this.refresh();
      }
    });
  }

  private showError(err: any): void {
    this.error = err.error?.message
      || 'The operation could not be completed.';
  }
}
