package by.bsuir.medcheck.common.protocol;

import by.bsuir.medcheck.common.dto.CheckItemDto;
import by.bsuir.medcheck.common.dto.CheckReportDto;
import by.bsuir.medcheck.common.dto.CheckResultItemDto;
import by.bsuir.medcheck.common.dto.ErrorResponse;
import by.bsuir.medcheck.common.dto.LoginRequest;
import by.bsuir.medcheck.common.dto.MedicationFindingGroupDto;
import by.bsuir.medcheck.common.exception.ErrorCode;
import by.bsuir.medcheck.common.exception.ProtocolException;
import by.bsuir.medcheck.common.model.AnalysisResultType;
import by.bsuir.medcheck.common.model.CheckStatus;
import by.bsuir.medcheck.common.model.SeverityLevel;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JsonCodecTest {

    @Test
    void shouldSerializeAndDeserializeProtocolRequestWithPayload() {
        ProtocolRequest request = ProtocolRequest.builder(CommandType.LOGIN)
                .requestId("req-123")
                .authToken("tok-abc")
                .payload(new LoginRequest("demo", "demo123"))
                .build();

        byte[] json = JsonCodec.toJsonBytes(request);
        ProtocolRequest restored = JsonCodec.fromJsonBytes(json, ProtocolRequest.class);

        assertEquals("req-123", restored.getRequestId());
        assertEquals(CommandType.LOGIN, restored.getCommand());
        assertEquals("tok-abc", restored.getAuthToken());
        LoginRequest login = restored.payloadAs(LoginRequest.class);
        assertNotNull(login);
        assertEquals("demo", login.login());
        assertEquals("demo123", login.password());
    }

    @Test
    void shouldSerializeAndDeserializeCheckReportAndErrorResponse() {
        Instant now = Instant.parse("2026-10-15T10:15:30Z");
        CheckResultItemDto finding = new CheckResultItemDto(
                AnalysisResultType.INTERACTION,
                SeverityLevel.CONTRAINDICATED,
                3L,
                "Варфарин Никомед",
                "Ацетилсалициловая кислота + Варфарин",
                "Риск кровотечений",
                "Консультация врача",
                "Учебный справочник"
        );
        CheckReportDto report = CheckReportDto.builder()
                .checkId(55L)
                .newDrugId(1L)
                .newDrugName("Аспирин Кардио")
                .checkedAt(now)
                .catalogVersion("v1.0-edu-test")
                .status(CheckStatus.COMPLETED)
                .disclaimer("Информационное предупреждение")
                .items(List.of(new CheckItemDto(1L, "NEW_DRUG", "Аспирин Кардио")))
                .results(List.of(finding))
                .groupedFindings(List.of(new MedicationFindingGroupDto(3L, "Варфарин Никомед", List.of(finding))))
                .build();

        byte[] bytes = JsonCodec.toJsonBytes(report);
        CheckReportDto restored = JsonCodec.fromJsonBytes(bytes, CheckReportDto.class);

        assertEquals(55L, restored.getCheckId());
        assertEquals(now, restored.getCheckedAt());
        assertEquals(SeverityLevel.CONTRAINDICATED, restored.getResults().get(0).severity());
        assertEquals(1, restored.getGroupedFindings().size());

        ErrorResponse err = ErrorResponse.of(ErrorCode.ACCESS_DENIED, "Запрещено");
        ErrorResponse restoredErr = JsonCodec.fromJsonBytes(JsonCodec.toJsonBytes(err), ErrorResponse.class);
        assertEquals(ErrorCode.ACCESS_DENIED, restoredErr.getCode());
        assertEquals("Запрещено", restoredErr.getMessage());
    }

    @Test
    void shouldThrowProtocolExceptionOnMalformedJson() {
        byte[] malformed = "{bad-json".getBytes(StandardCharsets.UTF_8);
        assertThrows(ProtocolException.class, () -> JsonCodec.fromJsonBytes(malformed, ProtocolRequest.class));
    }
}