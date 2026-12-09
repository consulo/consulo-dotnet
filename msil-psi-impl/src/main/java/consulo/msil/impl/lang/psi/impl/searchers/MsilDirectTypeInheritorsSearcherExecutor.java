/*
 * Copyright 2013-2017 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package consulo.msil.impl.lang.psi.impl.searchers;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.ReadAction;
import consulo.application.progress.ProgressIndicatorProvider;
import consulo.dotnet.psi.DotNetTypeDeclaration;
import consulo.dotnet.psi.DotNetTypeList;
import consulo.dotnet.psi.search.searches.DirectTypeInheritorsSearch;
import consulo.dotnet.psi.search.searches.DirectTypeInheritorsSearchExecutor;
import consulo.internal.dotnet.msil.decompiler.util.MsilHelper;
import consulo.language.psi.scope.EverythingGlobalScope;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.msil.impl.lang.psi.impl.elementType.stub.index.MsilExtendsListIndex;
import consulo.util.lang.StringUtil;

import java.util.*;
import java.util.function.Predicate;

@ExtensionImpl
public class MsilDirectTypeInheritorsSearcherExecutor implements DirectTypeInheritorsSearchExecutor {
    @Override
    public boolean execute(DirectTypeInheritorsSearch.SearchParameters p, Predicate<? super DotNetTypeDeclaration> consumer) {
        String vmQName = p.getVmQName();

        /*if (DotNetTypes.System_Object.equals(qualifiedName)) {
            final SearchScope scope = useScope;

            return AllClassesSearch.search(scope, aClass.getProject()).forEach(typeDcl -> {
                if (typeDcl.isInterface()) {
                    return consumer.process(typeDcl);
                }
                final DotNetTypeDeclaration superClass = typeDcl.getSuperClass();
                if (superClass != null && DotNetTypes.System_Object.equals(ReadAction.compute(superClass::getPresentableQName))) {
                    return consumer.process(typeDcl);
                }
                return true;
            });
        }*/

        GlobalSearchScope scope = p.getScope() instanceof GlobalSearchScope gs ? gs : new EverythingGlobalScope(p.getProject());
        String searchKey = MsilHelper.cutGenericMarker(StringUtil.getShortName(vmQName));

        if (StringUtil.isEmpty(searchKey)) {
            return true;
        }

        Collection<DotNetTypeList> candidates =
            ReadAction.compute(() -> MsilExtendsListIndex.getInstance().get(searchKey, p.getProject(), scope));

        Map<String, List<DotNetTypeDeclaration>> classes = new HashMap<>();

        for (DotNetTypeList referenceList : candidates) {
            ProgressIndicatorProvider.checkCanceled();

            ReadAction.run(() -> {
                DotNetTypeDeclaration candidate = (DotNetTypeDeclaration) referenceList.getParent();
                if (!checkInheritance(p, vmQName, candidate)) {
                    return;
                }

                String fqn = candidate.getPresentableQName();
                List<DotNetTypeDeclaration> list = classes.get(fqn);
                if (list == null) {
                    list = new ArrayList<>();
                    classes.put(fqn, list);
                }
                list.add(candidate);
            });
        }

        for (List<DotNetTypeDeclaration> sameNamedClasses : classes.values()) {
            for (DotNetTypeDeclaration sameNamedClass : sameNamedClasses) {
                if (!consumer.test(sameNamedClass)) {
                    return false;
                }
            }
        }

        return true;
    }

    @RequiredReadAction
    private static boolean checkInheritance(DirectTypeInheritorsSearch.SearchParameters p, String vmQName, DotNetTypeDeclaration candidate) {
        return !p.isCheckInheritance() || candidate.isInheritor(vmQName, false);
    }
}
