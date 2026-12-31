/*
 * Copyright 2013-2016 must-be.org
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

package consulo.dotnet.debugger.impl.breakpoint.ui;

import consulo.dotnet.debugger.impl.breakpoint.properties.DotNetMethodBreakpointProperties;
import consulo.execution.debug.breakpoint.XLineBreakpoint;
import consulo.execution.debug.breakpoint.ui.XBreakpointCustomPropertiesPanel;
import consulo.localize.LocalizeValue;
import consulo.ui.CheckBox;
import consulo.ui.Component;
import consulo.ui.ValueComponent;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.event.ComponentEventListener;
import consulo.ui.event.ValueComponentEvent;
import consulo.ui.layout.LabeledLayout;
import consulo.ui.layout.VerticalLayout;

/**
 * @author VISTALL
 * @since 03.05.2016
 */
public class DotNetMethodBreakpointPropertiesPanel extends XBreakpointCustomPropertiesPanel<XLineBreakpoint<DotNetMethodBreakpointProperties>> {
    private CheckBox myWatchEntryCheckBox;
    private CheckBox myWatchExitCheckBox;

    @Override
    @RequiredUIAccess
    public Component getUIComponent() {
        myWatchEntryCheckBox = CheckBox.create(LocalizeValue.localizeTODO("Method entry"));
        myWatchExitCheckBox = CheckBox.create(LocalizeValue.localizeTODO("Method exit"));

        VerticalLayout watchLayout = VerticalLayout.create();
        watchLayout.add(myWatchEntryCheckBox);
        watchLayout.add(myWatchExitCheckBox);

        ComponentEventListener<ValueComponent<Boolean>, ValueComponentEvent<Boolean>> listener = valueEvent -> {
            Component source = valueEvent.getComponent();
            if (!myWatchEntryCheckBox.getValue() && !myWatchExitCheckBox.getValue()) {
                CheckBox toCheck = null;
                if (myWatchEntryCheckBox.equals(source)) {
                    toCheck = myWatchExitCheckBox;
                }
                else if (myWatchExitCheckBox.equals(source)) {
                    toCheck = myWatchEntryCheckBox;
                }
                if (toCheck != null) {
                    toCheck.setValue(true);
                }
            }
        };
        myWatchEntryCheckBox.addValueListener(listener);
        myWatchExitCheckBox.addValueListener(listener);
        return LabeledLayout.create(LocalizeValue.localizeTODO("Watch events"), watchLayout);
    }

    @Override
    @RequiredUIAccess
    public void loadFrom(XLineBreakpoint<DotNetMethodBreakpointProperties> breakpoint) {
        DotNetMethodBreakpointProperties properties = breakpoint.getProperties();
        if (properties == null) {
            return;
        }
        myWatchEntryCheckBox.setValue(properties.METHOD_ENTRY, false);
        myWatchExitCheckBox.setValue(properties.METHOD_EXIT, false);
    }

    @Override
    @RequiredUIAccess
    public void saveTo(XLineBreakpoint<DotNetMethodBreakpointProperties> breakpoint) {
        DotNetMethodBreakpointProperties properties = breakpoint.getProperties();
        if (properties == null) {
            return;
        }

        properties.METHOD_ENTRY = myWatchEntryCheckBox.getValue();
        properties.METHOD_EXIT = myWatchExitCheckBox.getValue();
    }
}
