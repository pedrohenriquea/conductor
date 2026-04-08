package io.github.conductor.core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Provides a human-readable label for a step class, used as a display name
 * in generated diagrams (PlantUML, Mermaid).
 *
 * <p>When present on a class that implements
 * {@link io.github.conductor.core.IStepWorkflow IStepWorkflow}, the diagram
 * renderers will use this label instead of the class simple name.</p>
 *
 * <p>Example usage:</p>
 * <pre>{@code
 * @StepLabel("Validar Pedido")
 * public class ValidarPedidoStep implements IStepWorkflow<PedidoContext, PedidoResponse> {
 *     @Override
 *     public void execute(PedidoContext context) {
 *         // validation logic
 *     }
 * }
 * }</pre>
 *
 * @see io.github.conductor.core.IDescribableStep
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface StepLabel {

    /**
     * The human-readable label for the step.
     *
     * @return the label text
     */
    String value();
}
