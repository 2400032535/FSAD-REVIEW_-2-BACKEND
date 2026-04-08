package com.activityhub.service;

import com.activityhub.dto.EventDTO;
import com.activityhub.entity.Event;
import com.activityhub.exception.ResourceNotFoundException;
import com.activityhub.repository.EventRepository;
import com.activityhub.repository.AttendanceRepository;
import com.activityhub.repository.UserRepository;
import com.activityhub.entity.Attendance;
import com.activityhub.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.Authentication;

@Service
public class EventService {

    @Autowired
    private EventRepository eventRepository;
    
    @Autowired
    private AttendanceRepository attendanceRepository;
    
    @Autowired
    private UserRepository userRepository;

    public EventDTO createEvent(EventDTO dto) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User creator = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Creator not found"));

        Event event = Event.builder()
                .name(dto.getName())
                .type(dto.getType())
                .date(dto.getDate())
                .time(dto.getTime())
                .venue(dto.getVenue())
                .description(dto.getDescription())
                .defaultPoints(dto.getDefaultPoints())
                .creator(creator)
                .attendanceLocked(false)
                .build();
        
        Event saved = eventRepository.save(event);
        return mapToDTO(saved);
    }

    public List<EventDTO> getAllEvents() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();
        User currentUser = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        List<Event> events;
        if (isAdmin) {
            events = eventRepository.findAll();
        } else {
            // For Faculty, return only their own events. 
            // Note: Students might need to see all events to register, 
            // so we check if it's ROLE_FACULTY specifically if needed.
            // But usually, ROLE_STUDENT is handled differently or sees all.
            boolean isFaculty = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_FACULTY"));
            
            if (isFaculty) {
                events = eventRepository.findByCreatorId(currentUser.getId());
            } else {
                // Students see all events to register
                events = eventRepository.findAll();
            }
        }

        return events.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public EventDTO getEventById(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));
        return mapToDTO(event);
    }

    public List<EventDTO> getEventsByDate(LocalDate date) {
        return eventRepository.findByDate(date).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public EventDTO updateEvent(Long id, EventDTO dto) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));
        
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isStudent = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_STUDENT"));
        
        if (!isStudent) {
            checkOwnership(event);
            
            if (dto.getName() != null) event.setName(dto.getName());
            if (dto.getType() != null) event.setType(dto.getType());
            if (dto.getDate() != null) event.setDate(dto.getDate());
            if (dto.getTime() != null) event.setTime(dto.getTime());
            if (dto.getVenue() != null) event.setVenue(dto.getVenue());
            if (dto.getDescription() != null) event.setDescription(dto.getDescription());
            if (dto.getDefaultPoints() != null) event.setDefaultPoints(dto.getDefaultPoints());
            
            if (dto.isAttendanceLocked() != event.isAttendanceLocked()) {
                 event.setAttendanceLocked(dto.isAttendanceLocked());
            }
        }

        // Process registrations sent from the frontend when students click "Register" or "Unregister"
        if (dto.getRegistrations() != null) {
            java.util.Set<Long> incomingStudentIds = dto.getRegistrations().stream()
                .map(EventDTO.RegistrationDTO::getStudentId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());

            List<Attendance> existing = attendanceRepository.findByEventId(event.getId());
            for (Attendance a : existing) {
                if (a.getStudent() != null && !incomingStudentIds.contains(a.getStudent().getId())) {
                    attendanceRepository.delete(a);
                }
            }

            for (EventDTO.RegistrationDTO reg : dto.getRegistrations()) {
                if (reg.getStudentId() != null) {
                    User student = userRepository.findById(reg.getStudentId()).orElse(null);
                    if (student != null) {
                        java.util.Optional<Attendance> opt = attendanceRepository.findByEventIdAndStudentId(event.getId(), student.getId());
                        if (opt.isEmpty()) {
                            Attendance a = new Attendance();
                            a.setEvent(event);
                            a.setEventName(event.getName());
                            a.setStudent(student);
                            a.setStudentName(student.getName());
                            a.setAttended(reg.isAttended());
                            a.setPoints(0); // Points are calculated globally at bulk-finalize
                            attendanceRepository.save(a);
                        }
                    }
                }
            }
        }

        Event updated = eventRepository.save(event);
        return mapToDTO(updated);
    }

    public void deleteEvent(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));
        checkOwnership(event);
        eventRepository.delete(event);
    }

    private void checkOwnership(Event event) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        if (isAdmin) return;

        String email = auth.getName();
        if (event.getCreator() == null || !event.getCreator().getEmail().equals(email)) {
            throw new RuntimeException("You do not have permission to modify this event.");
        }
    }

    private EventDTO mapToDTO(Event event) {
        List<EventDTO.RegistrationDTO> regs = attendanceRepository.findByEventId(event.getId()).stream()
                .map(a -> new EventDTO.RegistrationDTO(a.getStudent() != null ? a.getStudent().getId() : null, a.isAttended()))
                .filter(r -> r.getStudentId() != null)
                .collect(Collectors.toList());
                
        return EventDTO.builder()
                .id(event.getId())
                .name(event.getName())
                .type(event.getType())
                .date(event.getDate())
                .time(event.getTime())
                .venue(event.getVenue())
                .description(event.getDescription())
                .defaultPoints(event.getDefaultPoints())
                .attendanceLocked(event.isAttendanceLocked())
                .registrations(regs)
                .build();
    }
}
