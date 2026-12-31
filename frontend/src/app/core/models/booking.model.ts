export interface WellnessClass {
  id: number;
  title: string;
  description: string;
  startTime: string;
  endTime: string;
  capacity: number;
  coachId: number;
  coachName: string;
  availableSpots: number;
}

export interface ClassBooking {
  id: number;
  classId: number;
  classTitle: string;
  startTime: string;
  endTime: string;
  memberId: number;
  memberName: string;
  status: string;
  checkedIn: boolean;
}

export interface CoachAvailability {
  id: number;
  coachId: number;
  coachName: string;
  startTime: string;
  endTime: string;
  booked: boolean;
}

export interface Consultation {
  id: number;
  memberId: number;
  memberName: string;
  coachId: number;
  coachName: string;
  startTime: string;
  endTime: string;
  status: string;
  feedback: string | null;
}

export interface ClassRequest {
  title: string;
  description: string;
  startTime: string;
  endTime: string;
  capacity: number;
}

export interface AvailabilityRequest {
  startTime: string;
  endTime: string;
}
