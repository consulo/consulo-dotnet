/*
 * Copyright 2013-2015 must-be.org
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
package consulo.dotnet.run.impl.coverage;

import consulo.execution.coverage.data.CoverageLine;
import consulo.execution.coverage.data.CoverageProjectData;
import consulo.execution.coverage.data.CoverageUnit;
import consulo.annotation.access.RequiredReadAction;
import consulo.dotnet.psi.DotNetNamedElement;
import consulo.dotnet.psi.DotNetTypeDeclaration;
import consulo.dotnet.psi.resolve.DotNetNamespaceAsElement;
import consulo.dotnet.psi.resolve.DotNetPsiSearcher;
import consulo.execution.coverage.CoverageSuitesBundle;
import consulo.execution.coverage.CoverageViewManager;
import consulo.execution.coverage.localize.ExecutionCoverageLocalize;
import consulo.execution.coverage.view.CoverageListRootNode;
import consulo.execution.coverage.view.CoverageRatio;
import consulo.execution.coverage.view.CoverageViewColumn;
import consulo.execution.coverage.view.CoverageViewExtension;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiNamedElement;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.project.ui.view.tree.AbstractTreeNode;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/**
 * @author VISTALL
 * @since 2015-01-10
 */
public class DotNetCoverageViewExtension extends CoverageViewExtension {
    private final GlobalSearchScope mySearchScope;

    public DotNetCoverageViewExtension(Project project, CoverageSuitesBundle suitesBundle, CoverageViewManager.StateBean stateBean) {
        super(project, suitesBundle, stateBean);
        mySearchScope = getSuitesBundle().getSearchScope(getProject());
    }

    @RequiredReadAction
    private @Nullable CoverageRatio getRatio(@Nullable Object value) {
        if (value instanceof DotNetTypeDeclaration typeDeclaration) {
            String vmQName = typeDeclaration.getVmQName();
            CoverageProjectData data = vmQName == null ? null : getSuitesBundle().getCoverageData();
            CoverageUnit unit = data == null ? null : data.getUnit(vmQName);
            if (unit == null) {
                return null;
            }

            int covered = 0;
            int total = 0;
            for (CoverageLine line : unit.getLines()) {
                if (line != null) {
                    if (line.getHits() > 0) {
                        covered++;
                    }
                    total++;
                }
            }
            return new CoverageRatio(covered, total);
        }
        if (value instanceof DotNetNamespaceAsElement namespaceAsElement) {
            CoverageRatio sum = null;
            for (PsiElement child : namespaceAsElement.getChildren(mySearchScope, DotNetNamespaceAsElement.ChildrenFilter.NONE)) {
                CoverageRatio ratio = getRatio(child);
                if (ratio != null) {
                    sum = sum == null ? ratio : new CoverageRatio(sum.covered() + ratio.covered(), sum.total() + ratio.total());
                }
            }
            return sum;
        }
        return null;
    }

    @Override
    public List<AbstractTreeNode> getChildrenNodes(AbstractTreeNode node) {
        return myProject.getApplication().runReadAction((Supplier<List<AbstractTreeNode>>) () -> {
            List<AbstractTreeNode> nodes = new ArrayList<>();
            Object element = node.getValue();
            if (element instanceof DotNetNamespaceAsElement namespaceAsElement) {
                Collection<PsiElement> children =
                    namespaceAsElement.getChildren(mySearchScope, DotNetNamespaceAsElement.ChildrenFilter.NONE);
                for (PsiElement child : children) {
                    if (child instanceof PsiNamedElement namedElement) {
                        CoverageListRootNode e = new CoverageListRootNode(getProject(), namedElement, getSuitesBundle(),
                            getStateBean()
                        );
                        e.setParent(node);
                        nodes.add(e);
                    }
                }
            }
            else if (element instanceof DotNetTypeDeclaration typeDeclaration) {
                for (DotNetNamedElement members : typeDeclaration.getMembers()) {
                    if (members instanceof DotNetTypeDeclaration) {
                        CoverageListRootNode e = new CoverageListRootNode(getProject(), members, getSuitesBundle(), getStateBean());
                        e.setParent(node);
                        nodes.add(e);
                    }
                }
            }
            return nodes;
        });
    }

    @Override
    public List<CoverageViewColumn> createColumns() {
        return List.of(new CoverageViewColumn() {
            @Override
            public LocalizeValue getHeader() {
                return ExecutionCoverageLocalize.coverageViewColumnLines();
            }

            @Override
            @RequiredReadAction
            public @Nullable CoverageRatio getValue(AbstractTreeNode node) {
                return getRatio(node.getValue());
            }
        });
    }

    @Nullable
    @Override
    public PsiElement getParentElement(PsiElement element) {
        return element.getParent();
    }

    @Override
    @RequiredReadAction
    public AbstractTreeNode createRootNode() {
        DotNetNamespaceAsElement namespace = DotNetPsiSearcher.getInstance(getProject()).findNamespace("", mySearchScope);
        return new CoverageListRootNode(getProject(), namespace, getSuitesBundle(), getStateBean());
    }
}
