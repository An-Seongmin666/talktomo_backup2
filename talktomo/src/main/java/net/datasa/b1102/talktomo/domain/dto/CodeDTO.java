package net.datasa.b1102.talktomo.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.datasa.b1102.talktomo.domain.entity.CodeEntity;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CodeDTO {
    private String codeGroup;
    private String codeDetail;
    private String name;

    public static CodeDTO toDTO(CodeEntity entity) {
        return new CodeDTO(
                entity.getCodeID().getCodeGroup(),
                entity.getCodeID().getCodeDetail(),
                entity.getName()
        );
    }
}