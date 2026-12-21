package com.softicar.platform.emf.management;

import com.softicar.platform.common.date.Day;
import com.softicar.platform.dom.refresh.bus.IDomRefreshBusEvent;
import com.softicar.platform.emf.AbstractEmfTest;
import com.softicar.platform.emf.table.IEmfTable;
import com.softicar.platform.emf.table.row.IEmfTableRow;
import com.softicar.platform.emf.test.simple.EmfTestObject;
import com.softicar.platform.emf.test.simple.scoped.EmfScopedTestObject;
import java.util.Optional;
import org.junit.Test;
import org.mockito.Mockito;

/**
 * Tests the class {@link EmfManagementDiv}.
 *
 * @author Semsudin Mekanic
 */
public class EmfManagementDivTest extends AbstractEmfTest {

	private final IDomRefreshBusEvent event;
	private final EmfTestObject testObject;
	private final EmfScopedTestObject scopedTestObject;

	public EmfManagementDivTest() {

		this.event = Mockito.mock(IDomRefreshBusEvent.class);
		this.testObject = new EmfTestObject()//
			.setActive(true)
			.setName("parent")
			.setDay(Day.today())
			.save();
		this.scopedTestObject = new EmfScopedTestObject()//
			.setActive(true)
			.setScope(testObject)
			.setName("child")
			.setDay(Day.today())
			.save();
	}

	@Test
	public void testIsScopeChangedWithChangedScope() {

		Mockito.when(event.isChanged(scopedTestObject)).thenReturn(true);

		assertTrue(EmfManagementDiv.isScopeChanged(event, scopedTestObject));
	}

	@Test
	public void testIsScopeChangedWithChangedParentScope() {

		Mockito.when(event.isChanged(testObject)).thenReturn(true);

		assertTrue(EmfManagementDiv.isScopeChanged(event, scopedTestObject));
	}

	@Test
	public void testIsScopeChangedWithUnchangedScopes() {

		assertFalse(EmfManagementDiv.isScopeChanged(event, scopedTestObject));
	}

	@Test
	public void testIsScopeChangedWithoutScope() {

		assertFalse(EmfManagementDiv.isScopeChanged(event, null));
	}

	@Test(timeout = 10000)
	public void testIsScopeChangedWithCyclicScopes() {

		IEmfTableRow<?, ?> first = mockRowWithScope();
		IEmfTableRow<?, ?> second = mockRowWithScope();
		setScope(first, second);
		setScope(second, first);

		assertFalse(EmfManagementDiv.isScopeChanged(event, first));
	}

	private IEmfTableRow<?, ?> mockRowWithScope() {

		IEmfTableRow<?, ?> row = Mockito.mock(IEmfTableRow.class);
		Mockito.doReturn(Mockito.mock(IEmfTable.class)).when(row).table();
		return row;
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	private void setScope(IEmfTableRow<?, ?> row, Object scope) {

		IEmfTable table = row.table();
		Mockito.when(table.getScope(row)).thenReturn(Optional.of(scope));
	}
}
