
package com.api.gymmanager.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Time;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.api.gymmanager.dto.HorarioClases.request.CreateHorarioClaseRequest;
import com.api.gymmanager.dto.HorarioClases.response.HorarioClaseResponse;
import com.api.gymmanager.exception.BusinessRuleException;
import com.api.gymmanager.exception.ResourceAlreadyExistsException;
import com.api.gymmanager.exception.ResourceNotFoundException;
import com.api.gymmanager.model.Clase;
import com.api.gymmanager.model.HorarioClase;
import com.api.gymmanager.model.EnumModel.SemanaEnum;
import com.api.gymmanager.repository.ClaseRepository;
import com.api.gymmanager.repository.HorarioClaseRepository;

@ExtendWith(MockitoExtension.class)
class HorarioClaseServiceTest {

    @Mock
    private HorarioClaseRepository horarioClaseRepository;

    @Mock
    private ClaseRepository claseRepository;

    @InjectMocks
    private HorarioClaseService horarioClaseService;

    private Clase clase;

    @BeforeEach
    void setUp() {
        clase = new Clase();
        clase.setClaseId(1);
        clase.setNombreClase("Yoga");
        clase.setCapacidadClase(15);
    }

    private CreateHorarioClaseRequest crearRequest(
            String inicio, String fin) {

        return new CreateHorarioClaseRequest(
                SemanaEnum.Lunes,
                1,
                Time.valueOf(inicio),
                Time.valueOf(fin)
        );
    }

    @Test
    void crearHorario_valido_guardaCorrectamente() {

        CreateHorarioClaseRequest request =
                crearRequest("08:00:00", "09:00:00");

        when(claseRepository.findById(1))
                .thenReturn(Optional.of(clase));

        when(horarioClaseRepository
                .existsByClase_ClaseIdAndDiasClaseAndHoraInicioLessThanAndHoraFinGreaterThan(
                        1, SemanaEnum.Lunes,
                        Time.valueOf("09:00:00"),
                        Time.valueOf("08:00:00")))
                .thenReturn(false);

        when(horarioClaseRepository.save(any(HorarioClase.class)))
                .thenAnswer(invocation -> {
                    HorarioClase horario = invocation.getArgument(0);
                    horario.setHorarioId(1);
                    return horario;
                });

        HorarioClaseResponse response =
                horarioClaseService.createHorarioClase(request, false);

        assertEquals(1, response.horarioId());
        assertEquals(1, response.claseId());
        assertEquals(SemanaEnum.Lunes, response.diasClase());

        verify(horarioClaseRepository).save(any(HorarioClase.class));
    }

    @Test
    void crearHorario_horaFinalAnterior_lanzaBusinessRule() {

        CreateHorarioClaseRequest request =
                crearRequest("10:00:00", "09:00:00");

        assertThrows(
                BusinessRuleException.class,
                () -> horarioClaseService.createHorarioClase(request, false)
        );

        verify(horarioClaseRepository, never()).save(any());
    }

    @Test
    void crearHorario_horasIguales_lanzaBusinessRule() {

        CreateHorarioClaseRequest request =
                crearRequest("10:00:00", "10:00:00");

        assertThrows(
                BusinessRuleException.class,
                () -> horarioClaseService.createHorarioClase(request, false)
        );

        verify(horarioClaseRepository, never()).save(any());
    }

    @Test
    void crearHorario_conTraslapeSinConfirmacion_lanzaAlreadyExists() {

        CreateHorarioClaseRequest request =
                crearRequest("08:30:00", "09:30:00");

        when(claseRepository.findById(1))
                .thenReturn(Optional.of(clase));

        when(horarioClaseRepository
                .existsByClase_ClaseIdAndDiasClaseAndHoraInicioLessThanAndHoraFinGreaterThan(
                        1, SemanaEnum.Lunes,
                        Time.valueOf("09:30:00"),
                        Time.valueOf("08:30:00")))
                .thenReturn(true);

        assertThrows(
                ResourceAlreadyExistsException.class,
                () -> horarioClaseService.createHorarioClase(request, false)
        );

        verify(horarioClaseRepository, never()).save(any());
    }

    @Test
    void crearHorario_conTraslapeConfirmado_guardaCorrectamente() {

        CreateHorarioClaseRequest request =
                crearRequest("08:30:00", "09:30:00");

        when(claseRepository.findById(1))
                .thenReturn(Optional.of(clase));

        when(horarioClaseRepository
                .existsByClase_ClaseIdAndDiasClaseAndHoraInicioLessThanAndHoraFinGreaterThan(
                        1, SemanaEnum.Lunes,
                        Time.valueOf("09:30:00"),
                        Time.valueOf("08:30:00")))
                .thenReturn(true);

        when(horarioClaseRepository.save(any(HorarioClase.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        HorarioClaseResponse response =
                horarioClaseService.createHorarioClase(request, true);

        assertEquals(1, response.claseId());

        verify(horarioClaseRepository).save(any(HorarioClase.class));
    }

    @Test
    void crearHorario_claseInexistente_lanzaNotFound() {

        CreateHorarioClaseRequest request =
                crearRequest("08:00:00", "09:00:00");

        when(claseRepository.findById(1))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> horarioClaseService.createHorarioClase(request, false)
        );

        verify(horarioClaseRepository, never()).save(any());
    }
}
