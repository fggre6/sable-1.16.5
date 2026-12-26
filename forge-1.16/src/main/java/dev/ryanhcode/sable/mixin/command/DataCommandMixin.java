package dev.ryanhcode.sable.mixin.command;

import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.command.data_accessor.SubLevelDataAccessor;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.command.impl.data.DataCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Function;

@Mixin(DataCommand.class)
public class DataCommandMixin {

    @WrapOperation(method = "<clinit>", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/ImmutableList;of(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Lcom/google/common/collect/ImmutableList;", remap = false))
    private static <E> ImmutableList<Function<String, DataCommand.IDataProvider>> sable$allProviders(final E e1, final E e2, final E e3, final Operation<ImmutableList<Function<String, DataCommand.IDataProvider>>> original) {
        @SuppressWarnings("unchecked")
        final ImmutableList<Function<String, DataCommand.IDataProvider>> providers = (ImmutableList<Function<String, DataCommand.IDataProvider>>) ((Operation) original).call(e1, e2, e3);
        final ObjectArrayList<Function<String, DataCommand.IDataProvider>> mutableList = new ObjectArrayList<>(providers);
        mutableList.add(SubLevelDataAccessor.PROVIDER);

        return  ImmutableList.copyOf(mutableList);
    }
}