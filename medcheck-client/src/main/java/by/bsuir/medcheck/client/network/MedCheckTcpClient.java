
package by.bsuir.medcheck.client.network;

import by.bsuir.medcheck.client.config.ClientConfig;
import by.bsuir.medcheck.common.dto.AddUserMedicationRequest;
import by.bsuir.medcheck.common.dto.AuditLogDto;
import by.bsuir.medcheck.common.dto.AuthResponse;
import by.bsuir.medcheck.common.dto.ChangePasswordRequest;
import by.bsuir.medcheck.common.dto.CheckDrugRequest;
import by.bsuir.medcheck.common.dto.CheckReportDto;
import by.bsuir.medcheck.common.dto.CheckSummaryDto;
import by.bsuir.medcheck.common.dto.DrugDto;
import by.bsuir.medcheck.common.dto.ErrorResponse;
import by.bsuir.medcheck.common.dto.IdRequest;
import by.bsuir.medcheck.common.dto.InteractionRuleDto;
import by.bsuir.medcheck.common.dto.InteractionSourceDto;
import by.bsuir.medcheck.common.dto.LoginRequest;
import by.bsuir.medcheck.common.dto.PingResponse;
import by.bsuir.medcheck.common.dto.RegisterRequest;
import by.bsuir.medcheck.common.dto.SaveDrugRequest;
import by.bsuir.medcheck.common.dto.SaveInteractionRequest;
import by.bsuir.medcheck.common.dto.SaveSourceRequest;
import by.bsuir.medcheck.common.dto.SaveSubstanceRequest;
import by.bsuir.medcheck.common.dto.SearchRequest;
import by.bsuir.medcheck.common.dto.SubstanceDto;
import by.bsuir.medcheck.common.dto.UpdateProfileRequest;
import by.bsuir.medcheck.common.dto.UserMedicationDto;
import by.bsuir.medcheck.common.dto.UserProfileDto;
import by.bsuir.medcheck.common.exception.ErrorCode;
import by.bsuir.medcheck.common.exception.ProtocolException;
import by.bsuir.medcheck.common.protocol.CommandType;
import by.bsuir.medcheck.common.protocol.FramedSocketChannel;
import by.bsuir.medcheck.common.protocol.JsonCodec;
import by.bsuir.medcheck.common.protocol.ProtocolRequest;
import by.bsuir.medcheck.common.protocol.ProtocolResponse;
import com.fasterxml.jackson.databind.JavaType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class MedCheckTcpClient implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(MedCheckTcpClient.class);

    private final ClientConfig config;
    private final Object connectionLock = new Object();
    private final List<Consumer<ConnectionState>> stateListeners = new CopyOnWriteArrayList<>();

    private FramedSocketChannel channel;
    private volatile ConnectionState connectionState = ConnectionState.DISCONNECTED;
    private volatile String authToken;

    public MedCheckTcpClient(ClientConfig config) {
        this.config = Objects.requireNonNull(config);
    }

    public void addConnectionStateListener(Consumer<ConnectionState> listener) {
        stateListeners.add(listener);
        listener.accept(connectionState);
    }

    public ConnectionState getConnectionState() {
        return connectionState;
    }

    public ClientConfig getConfig() {
        return config;
    }

    public void updateEndpoint(String host, int port) {
        synchronized (connectionLock) {
            config.setHost(host);
            config.setPort(port);
            closeChannelQuietly();
            updateState(ConnectionState.DISCONNECTED);
        }
    }

    public String getAuthToken() {
        return authToken;
    }

    public void setAuthToken(String authToken) {
        this.authToken = authToken;
    }

    public PingResponse ping() throws IOException {
        return execute(CommandType.PING, null, singleType(PingResponse.class));
    }

    public AuthResponse login(LoginRequest request) throws IOException {
        AuthResponse response = execute(CommandType.LOGIN, request, singleType(AuthResponse.class));
        this.authToken = response.authToken();
        return response;
    }

    public AuthResponse register(RegisterRequest request) throws IOException {
        AuthResponse response = execute(CommandType.REGISTER, request, singleType(AuthResponse.class));
        this.authToken = response.authToken();
        return response;
    }

    public void logout() {
        try {
            if (authToken != null) {
                execute(CommandType.LOGOUT, null, singleType(String.class));
            }
        } catch (Exception e) {
            log.debug("Logout request failed cleanly: {}", e.getMessage());
        } finally {
            this.authToken = null;
        }
    }

    public UserProfileDto getProfile() throws IOException {
        return execute(CommandType.GET_PROFILE, null, singleType(UserProfileDto.class));
    }

    public UserProfileDto updateProfile(UpdateProfileRequest request) throws IOException {
        return execute(CommandType.UPDATE_PROFILE, request, singleType(UserProfileDto.class));
    }

    public void changePassword(ChangePasswordRequest request) throws IOException {
        execute(CommandType.CHANGE_PASSWORD, request, singleType(String.class));
    }

    public List<DrugDto> searchDrugs(String query) throws IOException {
        return execute(CommandType.SEARCH_DRUGS, new SearchRequest(query), listType(DrugDto.class));
    }

    public DrugDto getDrugDetails(Long drugId) throws IOException {
        return execute(CommandType.GET_DRUG_DETAILS, new IdRequest(drugId), singleType(DrugDto.class));
    }

    public List<UserMedicationDto> getUserMedications() throws IOException {
        return execute(CommandType.GET_USER_MEDICATIONS, null, listType(UserMedicationDto.class));
    }

    public UserMedicationDto addUserMedication(AddUserMedicationRequest request) throws IOException {
        return execute(CommandType.ADD_USER_MEDICATION, request, singleType(UserMedicationDto.class));
    }

    public void removeUserMedication(Long userMedicationId) throws IOException {
        execute(CommandType.REMOVE_USER_MEDICATION, new IdRequest(userMedicationId), singleType(String.class));
    }

    public CheckReportDto checkDrugInteraction(Long newDrugId) throws IOException {
        return execute(CommandType.CHECK_DRUG_INTERACTION, new CheckDrugRequest(newDrugId), singleType(CheckReportDto.class));
    }

    public List<CheckSummaryDto> getCheckHistory() throws IOException {
        return execute(CommandType.GET_CHECK_HISTORY, null, listType(CheckSummaryDto.class));
    }

    public CheckReportDto getCheckDetails(Long checkId) throws IOException {
        return execute(CommandType.GET_CHECK_DETAILS, new IdRequest(checkId), singleType(CheckReportDto.class));
    }

    public List<SubstanceDto> adminListSubstances(String query) throws IOException {
        return execute(CommandType.ADMIN_LIST_SUBSTANCES, new SearchRequest(query), listType(SubstanceDto.class));
    }

    public SubstanceDto adminSaveSubstance(SaveSubstanceRequest request) throws IOException {
        return execute(CommandType.ADMIN_SAVE_SUBSTANCE, request, singleType(SubstanceDto.class));
    }

    public List<DrugDto> adminListDrugs() throws IOException {
        return execute(CommandType.ADMIN_LIST_DRUGS, null, listType(DrugDto.class));
    }

    public DrugDto adminSaveDrug(SaveDrugRequest request) throws IOException {
        return execute(CommandType.ADMIN_SAVE_DRUG, request, singleType(DrugDto.class));
    }

    public List<InteractionRuleDto> adminListInteractions() throws IOException {
        return execute(CommandType.ADMIN_LIST_INTERACTIONS, null, listType(InteractionRuleDto.class));
    }

    public InteractionRuleDto adminSaveInteraction(SaveInteractionRequest request) throws IOException {
        return execute(CommandType.ADMIN_SAVE_INTERACTION, request, singleType(InteractionRuleDto.class));
    }

    public InteractionRuleDto adminDeactivateInteraction(Long id) throws IOException {
        return execute(CommandType.ADMIN_DEACTIVATE_INTERACTION, new IdRequest(id), singleType(InteractionRuleDto.class));
    }

    public List<InteractionSourceDto> adminListSources() throws IOException {
        return execute(CommandType.ADMIN_LIST_SOURCES, null, listType(InteractionSourceDto.class));
    }

    public InteractionSourceDto adminSaveSource(SaveSourceRequest request) throws IOException {
        return execute(CommandType.ADMIN_SAVE_SOURCE, request, singleType(InteractionSourceDto.class));
    }

    public List<AuditLogDto> adminGetAuditLog() throws IOException {
        return execute(CommandType.ADMIN_GET_AUDIT_LOG, null, listType(AuditLogDto.class));
    }

    private <T> T execute(CommandType command, Object payload, JavaType dataType) throws IOException {
        synchronized (connectionLock) {
            IOException lastIoError = null;
            for (int attempt = 1; attempt <= 2; attempt++) {
                try {
                    ensureConnected();
                    ProtocolRequest request = ProtocolRequest.builder(command)
                            .authToken(authToken)
                            .payload(payload)
                            .build();

                    channel.send(request);
                    JavaType responseType = JsonCodec.mapper()
                            .getTypeFactory()
                            .constructParametricType(ProtocolResponse.class, dataType);
                    ProtocolResponse<T> response = channel.receive(responseType);

                    if (!response.isSuccess()) {
                        ErrorResponse err = response.getError();
                        ErrorCode code = err != null ? err.getCode() : ErrorCode.INTERNAL_ERROR;
                        String msg = err != null ? err.getMessage() : "Неизвестная ошибка сервера";
                        throw new ServerRequestException(code, msg);
                    }
                    return response.getData();
                } catch (IOException | ProtocolException e) {
                    lastIoError = (e instanceof IOException io) ? io : new IOException(e.getMessage(), e);
                    log.warn("Network error on attempt {} for {}: {}", attempt, command, e.getMessage());
                    closeChannelQuietly();
                    if (attempt == 1) {
                        updateState(ConnectionState.RECONNECTING);
                        sleepQuietly(config.getReconnectDelayMs());
                    } else {
                        updateState(ConnectionState.DISCONNECTED);
                    }
                }
            }
            throw new IOException("Не удалось связаться с сервером (" + config.getHost() + ":" + config.getPort()
                    + "): " + (lastIoError != null ? lastIoError.getMessage() : "разрыв соединения"), lastIoError);
        }
    }

    private void ensureConnected() throws IOException {
        if (channel != null && !channel.isClosed()) {
            return;
        }
        Socket socket = new Socket();
        socket.connect(new InetSocketAddress(config.getHost(), config.getPort()), config.getConnectTimeoutMs());
        this.channel = new FramedSocketChannel(socket, config.getSocketTimeoutMs());
        updateState(ConnectionState.CONNECTED);
        log.info("Connected to MedCheck server at {}:{}", config.getHost(), config.getPort());
    }

    private void closeChannelQuietly() {
        if (channel != null) {
            try {
                channel.close();
            } catch (IOException ignored) {
            } finally {
                channel = null;
            }
        }
    }

    private void updateState(ConnectionState newState) {
        this.connectionState = newState;
        for (Consumer<ConnectionState> listener : stateListeners) {
            listener.accept(newState);
        }
    }

    private static void sleepQuietly(int millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static JavaType singleType(Class<?> clazz) {
        return JsonCodec.mapper().getTypeFactory().constructType(clazz);
    }

    private static JavaType listType(Class<?> elementClass) {
        return JsonCodec.mapper().getTypeFactory().constructCollectionType(List.class, elementClass);
    }

    @Override
    public void close() {
        synchronized (connectionLock) {
            closeChannelQuietly();
            updateState(ConnectionState.DISCONNECTED);
        }
    }
}